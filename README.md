# 8PT8 v1.0 — Modular Device Companion

This is the first implementation package for an owner-operated Android location-sharing companion.

## What is included
- Android app (Kotlin) with explicit Start/Stop sharing controls.
- Android foreground location service with a persistent notification while sharing.
- HTTPS-ready API client with per-device bearer token.
- Node.js/Express API server with PostgreSQL storage and one-time pairing code.
- Render deployment blueprint.
- GitHub Actions Android APK build workflow.

## Important Android behavior
Android controls runtime permissions. The app requests foreground location and notification permission when needed. Background location is a separate permission on Android versions that require it and may need to be enabled in system settings. The app cannot silently grant, permanently lock, or prevent revocation of permissions. Sharing stops if permission is revoked, the app is force-stopped, or Android terminates the service.

The app is intentionally visible and user-controlled. A persistent notification is shown while location sharing is active. This is not a stealth tracker.

## Defaults
- API deployment target: Render
- Location interval: 5 minutes
- Package: `com.luiz.eightpt8`
- App label: `8PT8`

## Deploy with Render Blueprint
1. Push this repository to GitHub with `render.yaml` at the repository root.
2. In Render, choose **New + → Blueprint** and select this GitHub repository.
3. Render reads `render.yaml` and proposes one web service plus one PostgreSQL database.
4. Review the resources and pricing, then apply the Blueprint.
5. After deployment, copy the web service's `https://...onrender.com` URL.
6. In `android/app/src/main/java/com/luiz/eightpt8/Config.kt`, replace `https://YOUR-8PT8-SERVICE.onrender.com` with that URL, commit and push. GitHub Actions then builds the APK.

The Blueprint generates `PAIRING_CODE` and `TOKEN_SECRET` automatically and connects the web service to PostgreSQL. Keep both generated values private. The smallest listed PostgreSQL plan is paid; review the current price shown in Render before applying. The web service is configured on Render's free plan and may spin down when idle.

## Pairing and use
1. Install the APK on the second phone.
2. Open 8PT8, enter the server URL and pairing code, and pair the device.
3. Grant location permission and notification permission when Android asks.
4. If Android asks for background location, follow the system Settings flow and select the appropriate allow option.
5. Press **Start sharing**. A persistent notification appears.
6. On your primary phone, open the server's `/devices` endpoint with the admin dashboard/client you build next, or query `/api/devices` using the admin token. The API is ready for a future Termux control client.
7. Press **Stop sharing** in the app or the notification to stop.

## API
- `GET /health`
- `POST /api/pair` `{ "pairingCode": "...", "deviceName": "..." }` -> `{ "deviceId": "...", "token": "..." }`
- `POST /api/location` (Bearer device token) `{ "latitude": ..., "longitude": ..., "accuracy": ..., "recordedAt": "ISO-8601" }`
- `GET /api/devices` (Bearer `ADMIN_TOKEN`) -> registered devices and last location
- `GET /api/devices/:id/locations` (Bearer `ADMIN_TOKEN`) -> recent history

For v1, the admin token is `TOKEN_SECRET`. Keep it private. Do not commit production secrets to GitHub.

## Build
The GitHub Actions workflow builds a debug APK and uploads it as an artifact. You can also build with Android Studio / Gradle on a computer with Android SDK installed.
