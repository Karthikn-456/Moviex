# MovieX — Android starter

MovieX is a Kotlin + Jetpack Compose Android starter with a dark, glass-inspired OTT interface.

## Included in this MVP
- Android app shell and MovieX branding
- Dark cinematic / translucent card UI
- Select videos from the device using Android's document picker
- In-app playback using AndroidX Media3 ExoPlayer
- Search within the local video library
- Placeholder section for a rights-checked public-domain catalogue

## Build
1. Install Android Studio (current stable) and Android SDK 35.
2. Open this folder in Android Studio.
3. Let Gradle sync.
4. Run the `app` configuration on an Android device or emulator (Android 8.0 / API 26 or newer).

## Public-domain catalogue
The catalogue is intentionally not populated with unverified movie links. Before adding a title, verify its public-domain status in the relevant country and verify that the actual video file is lawfully distributable.

## Build an APK using GitHub Actions
Push this project to GitHub and run the **Build MovieX APK** workflow. Download `MovieX-debug-apk` from the completed run to obtain `app-debug.apk`.
