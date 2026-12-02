# 8PT8 v2 — Termux and device test plan

## A. Install basic Termux tools
```fish
pkg update -y
pkg install git unzip curl -y
```

## B. Inspect the repository and manifest
```fish
cd ~/8PT8
find android -maxdepth 8 -type f | sort
grep -n "uses-permission" android/app/src/main/AndroidManifest.xml
```

## C. Install the APK
Download the GitHub Actions artifact `8PT8-Permission-Lab-v2-debug-apk`, extract it, then:
```fish
cd ~/storage/downloads
unzip -o 8PT8-Permission-Lab-v2-debug-apk.zip -d 8PT8-apk
```
The APK is normally `8PT8-apk/app-debug.apk`. Open it with Android's package installer:
```fish
termux-open 8PT8-apk/app-debug.apk
```

## D. Manual functional test (no ADB required)
1. Open 8PT8 Permission Lab.
2. Confirm each module initially reports NOT GRANTED or NOT APPLICABLE.
3. Request Camera; accept; press Refresh and confirm GRANTED.
4. Repeat for Microphone, Contacts, Foreground location, Notifications, Bluetooth, Nearby Wi-Fi.
5. Try SMS only as a permission-state test. Android may deny it because SMS permissions are restricted for many app installs. This is expected and is not a build failure.
6. Open the document picker, select a test file, and verify Android returns to the app. This is user-selected URI access, not broad storage permission.
7. Open Android app settings, revoke one permission, return to 8PT8 and press Refresh. Confirm status changes.
8. Reboot the phone and verify the app does not start any background service.

## E. Optional ADB verification from Termux
This is optional. It requires enabling Developer Options and Wireless debugging on the phone, then pairing Termux ADB. Do not do this if you do not want Developer Options enabled.
```fish
pkg install android-tools -y
adb pair PHONE_IP:PAIRING_PORT
# Enter the pairing code shown by Android.
adb connect PHONE_IP:ADB_PORT
adb devices
adb shell dumpsys package com.luiz.eightpt8
```
Use the actual IP and ports displayed by Android Wireless debugging. Pairing port and connection port are different.

## F. Expected results
- Runtime permissions show GRANTED only after Android grants them.
- SMS may remain denied/restricted.
- File access works through the Android document picker without READ_EXTERNAL_STORAGE.
- Revoking a permission in Android Settings is reflected after returning to the app.
- No network requests, background services, or location tracking occur in this version.
