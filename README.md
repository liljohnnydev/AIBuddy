# AI Buddy

An Android companion app with chat, a diary, favorite moments and local settings. The Android Studio source is now in this repository. The old APK was removed from the current revision because it contains embedded credentials.

Download the current APK from the [v2.1.0 release](https://github.com/liljohnnydev/AIBuddy/releases/tag/v2.1.0).

## Build

Install JDK 21 and Android SDK 35. Run `./gradlew assembleDebug` (or `gradlew.bat assembleDebug` on Windows). The APK is written to `app/build/outputs/apk/debug/`. GitHub Actions also builds an APK artifact on pushes.

## Use

The app starts in simulated chat mode, which works offline. To use online Gemini chat, choose **Online** in Settings, enter your own Gemini API key, and select a supported model. The key is stored in this app's private settings on your device and sent to Google's API during online chat. It is not embedded in the APK. Removing app data clears the key.

Moments are saved on the device. The old hardcoded image upload service was removed. Optional diagnostics now stay on the device and omit chat text. Cloud backups are disabled for the app. Existing cloud copies from older versions are not deleted by these changes.

## Updates and installation

The in-app update check looks for an APK in the latest GitHub release. The v2.1.0 release APK is built locally with the same signing certificate and package ID as the existing `Stable2` release, with a higher version code, so it can update that release in place. The GitHub Actions artifact is signed with a different temporary debug key and is for build verification or fresh installs only. A durable release signing key and automated signed release pipeline are still needed. Back up important local data before upgrading.

## Credential history

The original Android Studio project and historical APK contained an image hosting key and a Discord webhook URL. They were removed from the current source, but old copies and Git history can still expose them. Rotate both credentials at their providers.
