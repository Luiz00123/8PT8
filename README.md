# 8PT8 Permission Lab

A Capacitor Android test app for checking:
- Location permission and GPS coordinate reading.
- Camera permission and photo capture.
- Notification permission and local notification scheduling.

No trading dashboard, remote backend, account system, or data upload is included.

## GitHub Actions build
Push to `main` or manually run the `8PT8 Android APK` workflow. Download the `8PT8-debug-apk` artifact.

## Local APK folder
After downloading the Actions artifact ZIP, extract `app-debug.apk` into `~/8PT8/apk/`.

The app asks for each permission only after the user taps the related test button.
