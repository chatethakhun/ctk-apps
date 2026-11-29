package cc.ctkplayground.steamtracker.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/** A published Android release on GitHub that carries an APK asset. */
data class AppRelease(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
)

/**
 * Checks GitHub Releases for a newer Android build and downloads its APK.
 *
 * Uses its own OkHttp client on purpose: [ApiClient.httpClient] attaches the
 * app's API token, which must never be sent to GitHub.
 */
class AppUpdater(
    private val repo: String = "chatethakhun/ctk-apps",
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Returns the latest release, or null when it has no APK or no `android-vX.Y.Z` tag. */
    suspend fun latestRelease(): AppRelease? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "steam-tracker-android")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub responded ${response.code}")
            val body = response.body?.string() ?: error("Empty response from GitHub")
            val release = json.decodeFromString<GitHubRelease>(body)
            val match = TAG_PATTERN.matchEntire(release.tagName) ?: return@withContext null
            val (major, minor, patch) = match.destructured
            val apk = release.assets.firstOrNull { it.name.endsWith(".apk") }
                ?: return@withContext null
            AppRelease(
                versionName = "$major.$minor.$patch",
                versionCode = major.toInt() * 10000 + minor.toInt() * 100 + patch.toInt(),
                apkUrl = apk.downloadUrl,
            )
        }
    }

    /** Streams the APK into [dest], replacing any previous download. */
    suspend fun download(apkUrl: String, dest: File): File = withContext(Dispatchers.IO) {
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, "${dest.name}.part")
        val request = Request.Builder()
            .url(apkUrl)
            .header("User-Agent", "steam-tracker-android")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Download failed with ${response.code}")
            val source = response.body?.byteStream() ?: error("Empty download")
            source.use { input -> tmp.outputStream().use { input.copyTo(it) } }
        }
        if (dest.exists()) dest.delete()
        check(tmp.renameTo(dest)) { "Could not save the update file" }
        dest
    }

    @Serializable
    private data class GitHubRelease(
        @SerialName("tag_name") val tagName: String,
        val assets: List<GitHubAsset> = emptyList(),
    )

    @Serializable
    private data class GitHubAsset(
        val name: String,
        @SerialName("browser_download_url") val downloadUrl: String,
    )

    private companion object {
        val TAG_PATTERN = Regex("""android-v(\d+)\.(\d+)\.(\d+)""")
    }
}
