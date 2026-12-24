# Changelog

Notable changes to Presly are documented here. Unreleased work is grouped by the next app version.

## 1.3 (Unreleased)

### Improved
- Improved Discord login diagnostics and session handling.
- Improved gateway reconnection, heartbeat handling, connection status, and presence restoration.
- Improved Custom RPC configuration validation, lifecycle handling, and shutdown behavior.
- Improved Media RPC callback threading, active-session listener registration, permission-loss handling, and wake-lock management.
- Improved app detection when polling fails or Usage Access is revoked.
- Improved update checks, version comparison, and notification-permission handling.
- Restored the original Kizzy game catalogue API and removed the separate RAWG Worker dependency.
- Updated the About page layout and Quick Settings tile guidance.

### Added
- Added a Presly GitHub contributor-history link while retaining original Kizzy contributor attribution.
- Added an update prompt and notification for newer releases.
- Added persistent Quick Settings tile installation tracking.
- Added Android 12 instructions for manually adding the Presly Quick Settings tile.

### Fixed
- Fixed Discord session extraction racing the WebView startup by polling the session.
- Fixed login loading indefinitely when Discord rejects a session or never confirms READY.
- Fixed media-session callback registration on background threads and stopped sending empty media activities.
- Fixed release builds falling back to the debug signing key.
- Fixed release-tag validation against the configured app version.
- Fixed presence buttons and party details using outdated activity settings.
- Fixed the Quick Settings add action doing nothing on Android 12.

### Verification
- Source review completed for the changes listed above.
- Android build, APK signing inspection, and device testing are still pending.
