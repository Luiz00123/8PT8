# 8PT8

A deliberately blank Capacitor Android application used to verify the APK build and installation pipeline.

## Build locally (where Android SDK is installed)

```bash
npm install
npm run build
npx cap add android
npx cap sync android
cd android
./gradlew assembleDebug
```

## Build with GitHub Actions

1. Push this repository to GitHub.
2. Open **Actions**.
3. Run **8PT8 Android APK** (or push to `main`).
4. Download the `8PT8-debug-apk` artifact from the completed workflow.

The app intentionally has no dashboard, trading features, data collection, or permissions.
