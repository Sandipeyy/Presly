# Changelog

Changes worth mentioning are listed here. Entries stay under Unreleased until they are included in a release.

## Unreleased

### Added
- Added a release update prompt and notification.
- Added coverage for version comparison and gateway reconnect rules.

### Improved
- Custom RPC starts now replace an in-progress start instead of allowing overlapping presence builds.
- Custom RPC handles missing or invalid configuration without leaving a foreground service running.
- Wake locks used by Custom RPC now have a timeout and are renewed only while the service is active.
- Discord connection status and shutdown handling are more reliable.
- App detection recovers from individual polling errors and responds to Usage Access being revoked.

### Fixed
- Release builds no longer fall back to the debug signing key.
- Version comparison handles multi-digit components and prerelease versions correctly.
- Freshly fetched release information is used when checking for app updates.
- Discord session tokens are migrated to encrypted local storage without discarding the old value if migration fails.

### Notes
- The app version remains 1.0 (version code 1).
- Android builds and device testing have not yet been run for these changes.
