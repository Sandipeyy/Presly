# Changelog

Notable changes to Presly are documented here. Unreleased work is grouped by the next app version.

## 1.1.1 (Unreleased)

### Added
- Added a Discord profile link to the About screen.
- Added a link to Presly's GitHub contributor history while retaining original Kizzy contributor attribution.
- Added an update prompt and notification for newer releases.

### Improved
- Improved Discord session handling with encrypted local token storage and safer legacy-token migration.
- Improved gateway reconnection, heartbeat handling, connection status, and presence restoration.
- Improved Custom RPC configuration validation, lifecycle handling, and shutdown behavior.
- Improved Media RPC callback threading, permission-loss handling, and wake-lock management.
- Improved app detection when polling fails or Usage Access is revoked.
- Improved update checks, version comparison, and notification-permission handling.
- Preserved coroutine cancellation in network requests.
- Restored the original Kizzy game catalogue API and removed the separate RAWG Worker dependency.

### Fixed
- Fixed Discord login token extraction for JSON-quoted and raw session values.
- Added feedback when the login WebView cannot read a session value.
- Fixed media-session callback registration on background threads.
- Fixed release builds falling back to the debug signing key.
- Fixed release-tag validation against the configured app version.
- Fixed presence buttons and party details using outdated activity settings.

### Verification
- Android build and device testing are pending.
