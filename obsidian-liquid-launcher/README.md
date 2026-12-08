<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/ffbf5f04-1a7a-4147-b342-449eafe8d6ee

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Sync the project with its existing Gradle wrapper. Keep the current tool and dependency versions unless a specific compatibility error requires a change.
4. Configure `.env` only if you enable a feature that uses `GEMINI_API_KEY` (see `.env.example`).
5. Keep the existing debug signing configuration. This archive omits the ignored `debug.keystore` it references; create a local debug key in the project root if one is not already present:
   ```bash
   keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 10000
   ```
   This debug key is for local debug builds only, not release signing.
6. From the project root, run `./gradlew :app:assembleDebug`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
7. Install it with `adb install -r app/build/outputs/apk/debug/app-debug.apk`, or run the app from Android Studio on an emulator or physical device.
8. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.

## Smart Floating Toolbar

Open **Customization Center → Smart Floating Toolbar** to configure the optional floating handle and its shortcuts. Enabling it opens Android's **Display over other apps** settings; the handle appears over apps only after you grant that access. If access is denied, the existing home-screen toolbar continues to work.

The handle can be moved vertically, placed on either side, and tapped or swiped inward to open the action panel. Android keeps the status-bar edge gesture available for its notification shade, and secure system surfaces may suppress app overlays.

Android cloud backup and device transfer exclude the local Room databases because they can contain notification content. Use the launcher's **Backup & Restore** screen to export that data intentionally.
