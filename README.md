# AI Buddy

An Android companion app with chat, a diary, favorite moments and local settings. The Android Studio source is now in this repository. The old APK was removed from the current revision because it contains embedded credentials.

## Build

Install JDK 21 and Android SDK 35. Run `./gradlew assembleDebug` (or `gradlew.bat assembleDebug` on Windows). The APK is written to `app/build/outputs/apk/debug/`. GitHub Actions also builds an APK artifact on pushes.

## Use

The app starts in simulated chat mode, which works offline. To use online Gemini chat, choose **Online** in Settings, enter your own Gemini API key, and select a supported model. The key is stored in this app's private settings on your device and sent to Google's API during online chat. It is not embedded in the APK. Removing app data clears the key.

Moments are saved on the device. The old hardcoded image upload service was removed. Optional diagnostics now stay on the device and omit chat text. Cloud backups are disabled for the app. Existing cloud copies from older versions are not deleted by these changes.

## Updates and installation

The in-app update check looks for an APK in the latest GitHub release. Debug APKs use a local signing key and may not install over `AIBuddyV5.apk`; Android requires matching signatures for an in-place update. A signed release pipeline is needed for seamless upgrades. Back up any important local data before uninstalling an older build.

## Credential history

The original Android Studio project and historical APK contained an image hosting key and a Discord webhook URL. They were removed from the current source, but old copies and Git history can still expose them. Rotate both credentials at their providers.
