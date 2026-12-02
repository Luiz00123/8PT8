# 8PT8 Permission Lab

A small Capacitor Android test app. It currently tests:
- Location permission and a real GPS coordinate read.
- Camera permission and a real camera capture.
- Notification permission and a scheduled local notification.

No trading dashboard, account system, remote backend, or data upload is included.

## APK build
Push to `main` or manually run the `8PT8 Android APK` workflow from GitHub Actions.
Download the `8PT8-debug-apk` artifact.

## APK storage on the Termux device
The repository includes an `apk/` folder as the intended local holding area.
After downloading the Actions artifact ZIP into Android Downloads, extract `app-debug.apk`
into `~/8PT8/apk/`. Do not commit APK binaries to the Git repository.

## Permission behaviour
The app requests permissions only after a user taps the relevant button.
Android may deny, limit, or revoke permissions through system settings.
Location and camera tests require actual device hardware and user approval.
