# 8PT8 — Empty, non-launchable Android package

This package is intentionally minimal.

- No application UI or dashboard.
- No app-declared permissions.
- No MAIN/LAUNCHER intent filter, so Android should not show an app-drawer or home-screen icon.
- No background service or hidden execution.
- The package can still be found in Android Settings and inspected with ADB.
- Remove it through Android Settings > Apps or `adb uninstall com.luiz.eightpt8`.

The Capacitor activity remains in the manifest, but has no launcher entry. This is an installed, non-launchable package, not a background service.

The `apk/` folder is a local holding area for downloaded APK artifacts. Do not commit APK binaries.
