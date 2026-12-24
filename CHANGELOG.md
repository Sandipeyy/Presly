# Changelog

All notable changes to Presly are documented here.

This project follows a Keep a Changelog-style format. Changes are grouped by what users can expect, rather than by individual commits.

## [Unreleased]

### Added
- Added an update popup and release notification flow.
- Added version comparison tests for numeric versions, prereleases, build metadata, and invalid input.
- Added gateway reconnect rules with bounded exponential backoff and session-resume handling.
- Added this changelog to make maintenance and release changes easier to follow.

### Changed
- Update information now prefers the latest release fetched during the current app session, with the saved release as a fallback.
- Discord gateway connection status now checks the active socket and connection-ready state.
- Gateway shutdown now cancels the socket without blocking the calling thread.
- App detection refreshes its state when returning to the relevant screen and stops when Usage Access is unavailable.

### Fixed
- Removed the release-build fallback to the debug signing configuration.
- Corrected version ordering for values such as `1.10.0` and `1.9.0`.
- Improved app-detection error handling so one failed pass does not permanently stop polling.
- Improved release update handling when a fresh release response is available.

### Security
- Discord session tokens are stored with AndroidX EncryptedSharedPreferences backed by Android Keystore.
- Existing plaintext MMKV tokens are migrated only after the encrypted write succeeds; the legacy value is retained if secure-storage initialization or migration fails.
- Release packaging now requires configured signing credentials instead of silently using a debug key.
- Updated the privacy policy to describe local data, permissions, and external service use.

### Maintenance
- Added severity filters to diagnostic logs.
- Refreshed RPC status after permission changes.
- Kept `codemagic.yaml` in place; it was not changed as part of this work.

### Verification
- Repository changes have been reviewed and pushed, but the latest Android/Gradle build and device-level behavior have not yet been verified. This changelog does not imply that runtime tests passed.
