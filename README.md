# CTK Apps — Steam Tracker Android

Native Android client (Kotlin + Jetpack Compose) for the Steam Achievement Tracker API.

Backend / web live in **[st-achievement](https://github.com/chatethakhun/st-achievement)** (`apps/api`, `apps/web`).

## Prerequisites

- [Android Studio](https://developer.android.com/studio) (bundled JDK 17+ is fine; CI uses JDK 21)
- Android SDK 35
- API reachable from the emulator/device (local Docker/Bun API, or production)

## Setup

```bash
cp local.properties.example local.properties
# Edit sdk.dir and api.base.url if needed
```

Default `api.base.url` is `http://10.0.2.2:3001/` (Android emulator → host localhost).

On a physical device, set your machine’s LAN IP, e.g. `http://192.168.1.10:3001/`.

Production API default in release builds: `https://st-achievement.ctk-playground.cc/`.

## Build debug APK

```bash
./gradlew :app:assembleDebug
```

APK path: `app/build/outputs/apk/debug/app-debug.apk`

## Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Open in Android Studio

**File → Open** → select this repository root (`ctk-apps`).

## GitHub Release (Actions)

Push a tag matching `android-v*` on **this** repo — CI builds a release APK and attaches it to a GitHub Release.

```bash
git tag -a android-v1.4.0 -m "android-v1.4.0"
git push origin android-v1.4.0
```

Then open: https://github.com/chatethakhun/ctk-apps/releases

### Optional secret

| Secret | Purpose |
|--------|---------|
| `ANDROID_API_BASE_URL` | API origin baked into the APK (must end with `/`). Default: `https://st-achievement.ctk-playground.cc/` |

Repo → **Settings → Secrets and variables → Actions → New repository secret**

### Notes

- Workflow: [`.github/workflows/android-release.yml`](.github/workflows/android-release.yml)
- APK is signed with a **stable release keystore** stored in GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`), so every release can update the previous one in place. Keep a backup of the keystore: losing it means users must uninstall to switch keys.
- Local `assembleRelease` without those env vars falls back to the debug key
- Tag format: `android-vMAJOR.MINOR.PATCH` so `versionName` / `versionCode` are derived automatically
