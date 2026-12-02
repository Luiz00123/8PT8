# 8PT8 — Empty hidden-install APK

This build intentionally:
- has no user interface or web content;
- has no camera, location, microphone, notification, storage, or other runtime permissions;
- removes the Android MAIN/LAUNCHER intent filter, so it has no app-drawer/home-screen icon and cannot be opened by tapping an icon;
- remains an installed Android package and can be inspected in Android Settings or through ADB/Termux.

This is not a background service and does not run code in the background. No permissions are requested. To remove it, use Android Settings > Apps > 8PT8, or `adb uninstall com.luiz.eightpt8`.

The `apk/` directory is a local holding folder for downloaded build artifacts; generated APK files are not committed to Git.
