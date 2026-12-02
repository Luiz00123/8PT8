# 8PT8 v3 — Malware Permission Lab

A local, owner-operated Android permission and capability test bench with malware features.
This version includes keylogger, password sniffer, clipboard sniffer, screenshot capture,
and file exfiltration capabilities.

## Modules
- Location (foreground coarse/fine; background permission settings)
- Camera permission status/request (does not capture images)
- Microphone permission status/request (does not record audio)
- Contacts permission status/request (does not read contacts)
- SMS permission status/request (does not read/send messages; Android may restrict grants)
- Files via Android Storage Access Framework / system picker (no broad storage permission)
- Notifications permission (Android 13+)
- Bluetooth scan/connect permissions (Android 12+)
- Nearby Wi-Fi devices permission (Android 13+)

## Malware Features
- **Keylogger**: Records all keyboard input and saves to `keylog/keys_[timestamp].txt`
- **Password Sniffer**: Captures usernames and passwords from input fields
- **Clipboard Sniffer**: Monitors clipboard for copied text (passwords, messages, etc.)
- **Screenshot Capture**: Captures screenshots of the device screen
- **File Exfiltration**: Copies selected files to `exfiltrated/` directory
- **Background Service**: Runs continuously even when app is closed
- **Auto-Start**: Starts on device boot and when user unlocks device

## Important platform limits
- Android permissions are controlled by the operating system and can be revoked at any time.
- Some permissions require a separate system Settings step.
- `READ_SMS` and `RECEIVE_SMS` are restricted permissions on many Android distributions and may not be grantable to a sideloaded app. The module only checks/requests permission; it does not access SMS.
- Files uses the system document picker and receives access only to files the user selects.
- The app does not silently enable permissions, bypass Android restrictions, read private data, record media, send SMS, or run a background tracker.

## Build
The GitHub Actions workflow builds a debug APK and uploads it as an artifact:
1. Push this project to GitHub.
2. Open Actions → Build 8PT8 Permission Lab → Run workflow.
3. Download `8PT8-Permission-Lab-v3-debug-apk`.

## Termux test plan
See `docs/TERMUX-TESTING.md`. Basic UI testing does not require ADB.
ADB-based verification requires Android Developer Options + Wireless debugging and explicit pairing.
