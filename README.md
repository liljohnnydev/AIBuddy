# AI Buddy

AI Buddy is a small Android app for conversation, a private diary, mood check-ins, and saved moments.

[Download the current APK](https://github.com/liljohnnydev/AIBuddy/releases/latest)

## What it does

- **Chat:** Talk to Buddy through the hosted Gemini service, use your own Gemini key, or switch to simple offline replies.
- **Diary and moods:** Write and check in without an account. Entries stay on your device.
- **Moments:** Take or import photos and keep them locally. The old image host is no longer used.
- **Updates:** Check GitHub releases in Settings or enable daily checks. The APK is checked against its SHA-256 digest before Android offers to install it.

The interface uses a short home screen and a focused settings page. Notifications are optional. [Privacy](PRIVACY.md) and [terms](TERMS.md) are available in the app and here.

## Install

Download the APK from the latest release and open it on an Android 8.0 or newer device. Android may ask you to allow installation from your browser or file manager. If you already have the v2.1.0 release installed, the new APK uses the same package name and signing certificate, so it can update it in place.

The hosted chat service has usage limits. For direct use of your own key, add it under **Settings → Personal Gemini key**. That key is encrypted with Android Keystore and is not included in the APK. Offline replies need no network connection.

## Build

Install JDK 21 and Android SDK 35, then run:

```sh
./gradlew assembleDebug
```

On Windows, run `gradlew.bat assembleDebug`. The output is at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions builds a debug artifact for verification; it is signed with a different temporary key and will not update the release APK.

## Hosted chat

`server/buddy_proxy.py` is the small gateway behind `https://ai.liljohnny.xyz/buddy/chat`. It keeps the shared Google key on the server, accepts only the chat route, limits request size and rate, and does not log conversation bodies. The app can also send directly to Google when a user supplies a personal key. To run your own gateway, set `GEMINI_API_KEY` in a private environment file and serve the script behind HTTPS. Do not put that key in Android source or Git.

## Notes

Older versions uploaded moments and contained an image hosting key and a Discord webhook URL. Current source and releases no longer use either service. Old uploaded copies are outside the app's control. Rotate the historical credentials if they are still active.
