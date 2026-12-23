# AI Buddy privacy notice

Effective 22 December 2026.

AI Buddy stores chats, diary entries, moods, favorite moments and preferences on your device. A personal Google AI key you enter is encrypted with Android Keystore in app-private storage. The app does not create an account or upload moments to an image host.

Online chat sends your message and up to 8 recent messages to the AI Buddy gateway, which forwards them to Google's Gemini API. The gateway does not save chat content. It holds IP addresses and request times in memory for rate limiting; these reset when the service restarts. If you enter your own key, requests go directly from the app to Google instead. Google's handling of requests is governed by its own terms and privacy notices. Offline replies stay on your device.

The app checks GitHub releases for updates. Android Download Manager fetches an APK when you choose an update or enable automatic update checks. Check-in notifications are optional and generated on the device.

Use **Settings → Delete local data** to remove records, settings, the personal key and app-managed moment files from this device. Existing cloud copies created by older versions are outside this version's control. Uninstalling removes app-private data, subject to your device's backup behavior.

For privacy questions, [open an issue](https://github.com/liljohnnydev/AIBuddy/issues). Do not post private chats or API keys in a public issue.
