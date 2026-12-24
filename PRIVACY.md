# Privacy

Last reviewed: 24 December 2026

Presly runs on your Android device and does not require a Presly account. This policy describes the information the app handles and the external services it contacts.

## Information stored on your device

Presly stores preferences, saved presence configurations, profile information returned by Discord, the Discord session token, and diagnostic log entries on your device.

The Discord token is stored in AndroidX EncryptedSharedPreferences, protected by a key held in Android Keystore. On upgrade, Presly copies an existing token from the legacy MMKV preference into encrypted storage and removes the plaintext copy only after the encrypted write succeeds. If secure-storage initialization or migration fails, the legacy value is retained rather than deleted; the app will not use that legacy value as an authentication token until secure storage is available. Keep your device protected and do not share app data or diagnostic exports containing account information.

Diagnostic log entries are held in the app's in-memory log list (up to 300 entries); they are not a persistent log archive.

## Android permissions and feature data

- **Usage Access (Apps RPC):** Android provides the foreground package name. Presly checks this against the app selections stored locally and can publish the matching app name as your Discord activity.
- **Notification access (Media RPC):** Presly reads active media-session metadata such as title, artist, album and playback state, then uses the configured fields for your Discord activity.
- **Foreground services:** Presence modes can continue while Presly is not visible. Android displays an ongoing notification while a foreground service is active.
- **Photos and files:** When you select artwork, the chosen image or its URL is sent to the image service selected in the app. Presly does not upload images simply because they are stored on your device.

You can stop presence services and revoke the related Android access in system settings.

## External services

Presly contacts external services when you use the associated features:

- **Discord** (`discord.com`, `gateway.discord.gg`, `cdn.discordapp.com`, `media.discordapp.net`): sign-in, profile lookup, Rich Presence updates, and Discord-hosted avatars or artwork. The Discord token is used for Discord requests and the gateway connection.
- **Kizzy service** (`kizzy-api.cjjdxhdjd.workers.dev`): image URL processing and uploads, console-game catalogue, user lookup, and contributor information. When you use its artwork features, the selected image or image URL is sent to this separately operated service. The base URL is configurable in the project build configuration.
- **Imgur** (`api.imgur.com`): used when Imgur is enabled and configured with a client ID. Artwork you choose to upload through that option is sent to Imgur.
- **GitHub** (`api.github.com`): checks the Presly repository's latest release so the app can display update information.

Those services process information under their own terms and privacy policies.

## Diagnostics and crash reports

The crash screen displays crash details locally. The inspected crash-screen flow does not automatically upload crash reports to a Presly-operated reporting service. If you choose to share a crash report, Android opens the share sheet. Review the report before sending it; technical details such as a stack trace may reveal information about the activity that failed.

## Analytics and advertising

The inspected app configuration does not include an analytics account or in-app advertising integration. This should be reviewed again if new SDKs or services are added.

## Changes to this policy

This policy should be updated whenever the app's data handling changes.
