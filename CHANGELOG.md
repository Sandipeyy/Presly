# Changelog

Changes worth mentioning are listed here. Entries stay under Unreleased until they are included in a release.

## Unreleased

### Added
- Added the project Discord profile to the About links.
- Added a direct link to Presly GitHub contributor history in Credits.
- Kept the original Kizzy contributor list under a clearly labelled attribution section.

### Fixed
- Discord login now reads both JSON-quoted and raw session values instead of trimming token characters.
- The WebView confirms its JavaScript alert and reports when no login value was returned.
- Media RPC now registers media-session callbacks on the main looper.
- Restored the original Kizzy game catalogue API and removed the separate RAWG Worker integration.


### Added
- Added an update prompt and notification when a newer release is available.
- Added tests for version comparison and gateway reconnect rules.

### Improved
- Presence services now declare a foreground-service type that matches their monitoring and Discord connection work, rather than media playback.
- Network requests now preserve coroutine cancellation instead of returning it as an ordinary failure.
- Logging out clears both encrypted and any remaining legacy token storage.
- Custom RPC configuration validation now lives in the domain module and has unit test coverage.
- Custom RPC stops when Discord rejects the session instead of keeping its foreground service alive.
- Custom RPC handles repeated starts and invalid configuration more safely.
- Media RPC no longer holds an indefinite wake lock, and media-session updates run asynchronously with permission-loss handling.
- Wake locks are time-limited while Custom RPC is active.
- Discord reconnects are guarded against duplicate starts, and presence is re-applied after a disconnect.
- Discord connection status and shutdown handling are more reliable.
- Gateway heartbeat intervals are validated, and the live connection test now skips cleanly without a test token.
- Presence buttons and party details now use the current activity settings.
- App detection handles polling errors and revoked Usage Access permission.
- App detection restarts in place and resets fallback state on each run.

### Fixed
- Release builds no longer fall back to the debug signing key.
- Version comparison handles multi-digit and prerelease versions.
- Update checks use the latest release information.
- Update checks cancel older requests cleanly, and notification permission is requested only once.
- Release tags are checked against the APK's configured app version before building.
- Discord session tokens use encrypted local storage, with the old value kept if migration fails.

### Notes
- Current app version: 1.1 (version code 2).
- Android build and device testing are still pending.
