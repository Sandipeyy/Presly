# Privacy

Last reviewed: 24 December 2026

Presly runs on your Android device. It does not require a Presly account. This policy explains what the app stores locally, which Android permissions its features use, and which information is sent to external services when you use those features.

## Information stored on your device

Presly stores your preferences, saved presence configurations, Discord session token, and diagnostic logs locally on your device. Android backup behavior is controlled by your device settings.

Your Discord token is sensitive. Presly uses it to connect to Discord and retrieve your signed-in profile when needed. It is not sent to the image-hosting service or GitHub update endpoint.

## Android permissions and feature data

- **Usage Access (Apps RPC):** Android provides the package name of the app currently in the foreground. Presly uses this to check your enabled-app list and, when a match is found, can publish that app's name as your Discord activity. Presly does not need to upload your full app list to its own service.
- **Notification access (Media RPC):** Android exposes active media sessions to Presly. The app reads playback metadata such as the title, artist, album and playback state, then uses the configured fields for your Discord activity.
- **Foreground service:** Presence modes run as Android foreground services so they can continue while Presly is not on screen. Android displays an ongoing notification while a service is active.
- **Photos and files:** When you choose artwork from your device, the selected image is used for the upload feature you chose. Presly does not upload images simply because they are present on your device.

You can stop a presence service and revoke the related Android access in system settings.

## External services

Presly connects to the following services when the relevant feature is used:

- **Discord** (discord.com, gateway.discord.gg, cdn.discordapp.com, media.discordapp.net): sign-in, profile lookup, Rich Presence updates, and Discord-hosted avatars or artwork. Your Discord token is used for Discord requests and the gateway connection.
- **Kizzy image and profile service** (kizzy-api.cjjdxhdjd.workers.dev): image URL processing, image uploads, console-game catalogue, user lookup, and contributor information. When you use this service for artwork, the selected image or image URL is sent to it. The service is operated separately from Presly by the original Kizzy project. The base URL can be changed in the project's build configuration.
- **Imgur** (api.imgur.com): used only when you enable Imgur and configure an Imgur client ID. Artwork you choose to upload is sent to Imgur.
- **GitHub** (api.github.com): checks the Presly repository's latest release so the app can show update information.

These services have their own privacy policies and terms. Their handling of data is governed by those policies, not this document.

## Diagnostics and crash reports

Presly's diagnostic logs are kept on the device. Crash details are shown in the app's crash screen; they are not automatically uploaded by that screen. If you choose **Share crash logs**, Android opens the share sheet with a text report that includes the device manufacturer and model, Android version, Presly version, and stack trace. The report may contain technical details about the activity that caused the crash. Review it before sharing.

## Analytics and advertising

Presly does not include in-app advertising or an analytics account in the app's current implementation. It does not automatically send crash reports to a Presly-operated reporting service.

## Changes to this policy

If the app's data handling changes, this document should be updated alongside the relevant release.
