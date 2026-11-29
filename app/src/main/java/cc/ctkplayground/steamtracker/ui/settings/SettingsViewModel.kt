package cc.ctkplayground.steamtracker.ui.settings

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cc.ctkplayground.steamtracker.BuildConfig
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.SteamTrackerApp
import cc.ctkplayground.steamtracker.data.AppRelease
import cc.ctkplayground.steamtracker.data.AppUpdater
import cc.ctkplayground.steamtracker.data.TrackerRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val locale: String = "en",
    val theme: String = "system",
    val error: String? = null,
    val saved: Boolean = false,
    val updateChecking: Boolean = false,
    val updateAvailable: AppRelease? = null,
    val updateUpToDate: Boolean = false,
    val updateDownloading: Boolean = false,
    val updateMessage: String? = null,
)

class SettingsViewModel(
    application: Application,
    private val repository: TrackerRepository,
    private val updater: AppUpdater = AppUpdater(),
) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val locale = repository.currentLocale()
            val theme = repository.currentTheme()
            _state.update { it.copy(loading = false, locale = locale, theme = theme) }
        }
    }

    fun selectLocale(locale: String) {
        if (locale == _state.value.locale) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, saved = false, locale = locale) }
            try {
                val config = repository.updateLocale(locale)
                _state.update {
                    it.copy(
                        saving = false,
                        locale = config.locale,
                        // Keep local theme selection — locale API must not reset theme toggle.
                        saved = true,
                    )
                }
                toastSaved()
                // Apply after toast so Activity recreate does not swallow feedback.
                repository.applyLocale(config.locale)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val previous = repository.currentLocale()
                _state.update {
                    it.copy(
                        saving = false,
                        locale = previous,
                        error = e.message ?: "Failed to update language",
                        saved = false,
                    )
                }
            }
        }
    }

    fun selectTheme(theme: String) {
        if (theme == _state.value.theme) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, saved = false, theme = theme) }
            try {
                val config = repository.updateTheme(theme)
                _state.update {
                    it.copy(
                        saving = false,
                        theme = config.theme,
                        saved = true,
                    )
                }
                toastSaved()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                // Keep local theme selection; ThemeStore already applied it.
                _state.update {
                    it.copy(
                        saving = false,
                        error = e.message ?: "Failed to update theme",
                        saved = false,
                    )
                }
            }
        }
    }

    fun checkForUpdate() {
        val current = _state.value
        if (current.updateChecking || current.updateDownloading) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    updateChecking = true,
                    updateAvailable = null,
                    updateUpToDate = false,
                    updateMessage = null,
                )
            }
            try {
                val release = updater.latestRelease()
                val newer = release != null && release.versionCode > BuildConfig.VERSION_CODE
                _state.update {
                    it.copy(
                        updateChecking = false,
                        updateAvailable = if (newer) release else null,
                        updateUpToDate = release != null && !newer,
                        updateMessage = if (release == null) str(R.string.settings_update_no_release) else null,
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.update {
                    it.copy(updateChecking = false, updateMessage = str(R.string.settings_update_check_failed))
                }
            }
        }
    }

    fun downloadUpdate() {
        val release = _state.value.updateAvailable ?: return
        if (_state.value.updateDownloading) return
        viewModelScope.launch {
            _state.update { it.copy(updateDownloading = true, updateMessage = null) }
            try {
                val file = updater.download(
                    release.apkUrl,
                    File(getApplication<Application>().cacheDir, "updates/steam-tracker-update.apk"),
                )
                _state.update { it.copy(updateDownloading = false) }
                installApk(file)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.update {
                    it.copy(updateDownloading = false, updateMessage = str(R.string.settings_update_download_failed))
                }
            }
        }
    }

    private fun installApk(file: File) {
        val app = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
            // Android asks the user to allow this app to install packages; they then tap download again.
            val allow = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(allow)
            _state.update { it.copy(updateMessage = str(R.string.settings_update_allow_sources)) }
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val install = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(install)
    }

    private fun str(resId: Int): String = getApplication<Application>().getString(resId)

    private fun toastSaved() {
        Toast.makeText(
            getApplication(),
            getApplication<Application>().getString(R.string.settings_prefs_saved),
            Toast.LENGTH_SHORT,
        ).show()
    }

    companion object {
        fun factory(repository: TrackerRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                        as SteamTrackerApp)
                    SettingsViewModel(app, repository)
                }
            }
    }
}
