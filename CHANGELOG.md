# Changelog

Changes worth mentioning are listed here. Entries stay under Unreleased until they are included in a release.

## Unreleased

### Fixed
- Corrected the custom RPC screen's list item structure to resolve the debug build compilation error.

### Changed
- Bumped the app version to 1.1 (version code 2) for the next release.

### Added
- Added regression coverage for every supported RAWG console slug and its Android response label.
- Added a root API endpoint with service status, provider, and route information, with regression coverage.
- Added a clickable RAWG attribution to the console game catalogue screen in preparation for the new data source.
- Added an update prompt and notification when a newer release is available.
- Added a Cloudflare Worker for the console game catalogue, using RAWG as its planned data source.
- Added tests for version comparison and gateway reconnect rules.

### Improved
- Worker tests now create a fresh response for each parallel RAWG feed, avoiding reuse of consumed response bodies.
- Game titles are normalized consistently before duplicate detection, including Unicode compatibility characters and unusual spaces.
- Duplicate game records now keep the best available RAWG artwork, preferring a primary image over an additional image without extra requests.
- Game catalogue requests now report HTTP and decoding failures instead of treating them as an empty catalogue, and cancelled requests remain cancelled.
- Retrying the game catalogue cancels the previous request and replaces results rather than duplicating entries.
- Routed Android game catalogue requests to the Presly Worker while keeping shared API requests on the existing Kizzy service.
- Updated the Worker README to reflect the current Android API routing.
- Matched the game catalogue Worker's Wrangler name to the deployed `presly` service.
- Game artwork now falls back to RAWG’s additional background image when the primary image is missing or invalid, without making extra API requests.
- The game catalogue fetches a second RAWG page only when a first page is full, expanding coverage while keeping normal refreshes to two provider requests and capping them at four.
- The game catalogue combines recently added titles with release-ordered results and removes duplicate entries before returning them to the app.
- Added catalogue mappings for legacy consoles, including PlayStation 2/3, Xbox 360, Wii, Nintendo DS, GameCube, Game Boy Advance, PSP, and PlayStation Vita.
- Corrected Wii and Wii U labels so they are represented as separate platforms.
- Game entries now retain available artwork when duplicate catalogue records are merged.
- Missing or failed game and console images show the existing fallback image instead of an empty image area.
- Console labels are normalized before they are converted into the app's game model.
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
- Corrected README licence links to match the repository's uppercase `LICENSE` filename.
- Prevented distinct edition titles from being collapsed by the catalogue's duplicate matching.
- Release builds no longer fall back to the debug signing key.
- Version comparison handles multi-digit and prerelease versions.
- Update checks use the latest release information.
- Update checks cancel older requests cleanly, and notification permission is requested only once.
- Release tags are checked against the APK's configured app version before building.
- Discord session tokens use encrypted local storage, with the old value kept if migration fails.
- Removed the duplicate root-level `License` file and kept the canonical `LICENSE`.

### Notes
- Current app version: 1.1 (version code 2).
- The Android game catalogue now uses the deployed Presly RAWG Worker; shared API traffic remains on the existing Kizzy service.
- Worker and Android build tests have not been run in this environment.
