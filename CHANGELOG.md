# Changelog

Notable changes to Presly are documented here. Unreleased work is grouped by the next app version.

## 1.1.1 (Unreleased)

### Improved
- Improved the navigation drawer header, Help section spacing, and Quick Settings tile explanation.

### Added
- Added a Discord profile link to the About screen.
- Added a link to Presly's GitHub contributor history while retaining original Kizzy contributor attribution.
- Added an update prompt and notification for newer releases.

### Improved
- Improved Discord login by verifying the session with the Gateway before replacing saved credentials.
- Improved gateway reconnection, heartbeat handling, connection status, and presence restoration.
- Improved Custom RPC configuration validation, lifecycle handling, and shutdown behavior.
- Improved Media RPC callback threading, active-session listener registration, permission-loss handling, and wake-lock management.
- Improved app detection when polling fails or Usage Access is revoked.
- Improved update checks, version comparison, and notification-permission handling.
- Preserved coroutine cancellation in network requests.
- Restored the original Kizzy game catalogue API and removed the separate RAWG Worker dependency.

### Fixed
- Fixed Discord login token extraction for JSON-quoted and raw session values.
- Fixed login loading indefinitely when Discord rejects a session or never confirms READY.
- Fixed WebView navigation handling so the app route can finish loading before token extraction.
- Fixed Discord session extraction racing the app startup by polling the original WebView session until the token is available.
- Fixed media-session callback registration on background threads and stopped sending empty media activities.
- Fixed release builds falling back to the debug signing key.
- Fixed release-tag validation against the configured app version.
- Fixed presence buttons and party details using outdated activity settings.

### Verification
- Source review completed for the login recovery flow.
- Android build, APK signing inspection, and device testing are still pending.
