# Notice

**Presly** is a fork of **[Kizzy](https://github.com/dead8309/Kizzy)** by **[dead8309](https://github.com/dead8309)** and its
contributors. All credit for the app's foundation and features belongs to them. The in-app **About → Credits** screen still lists
the original contributors.

Presly is released under the **GNU General Public License v3.0**, the same licence as Kizzy (see the `License` file). The complete
source of every Presly release is available in this repository.

## Changes made in this fork
(GPL section 5 asks modified versions to state what changed and when.)

| Date | Change |
| --- | --- |
| 2026-11-26 | Forked from Kizzy (version 6.2). |
| 2026-11-26 | Renamed to **Presly**. Package and application ID `com.my.kizzy` -> `com.sandip.presly`; every class, file, resource and Gradle plugin name that carried the Kizzy name was renamed. |
| 2026-11-26 | New logo, launcher icon (adaptive and themed) and splash screen. |
| 2026-11-26 | Update check, About links and privacy link point to the Presly repository. Version reset to 1.0. |
| 2026-11-26 | Release signing reads `CM_KEYSTORE_*` environment variables (Codemagic) and falls back to the debug key. Added `codemagic.yaml`. |
| 2026-11-26 | Removed Kizzy's store listing, funding file, CI workflows and terms of service; added `PRIVACY.md`, `SETUP.md` and a new README. |
| 2026-11-26 | Source-file headers (the original author's copyright notice) are intentionally kept. |
| 2026-11-27 | New self-healing Discord gateway (`gateway/DiscordWebSocketImpl.kt`, `GatewayRules.kt`): reconnects with backoff, resumes or re-logs in, detects dead connections, re-sends the presence after every login or if Discord clears it, and never waits forever. The design follows the gateway resilience work in [Kizzy Enhanced](https://github.com/himyjan/Kizzy-Enhanced) by himyjan, which follows [YuuzuTH/Kizzy](https://github.com/YuuzuTH/Kizzy). |
| 2026-11-27 | App detection rewritten (`AppDetectionService.kt`): reads Android's usage *events* instead of a daily summary that returned nothing when only one app was used, checks every 2 seconds, retries after errors instead of stopping, applies changes to the enabled-app list without a restart, updates the presence when you switch between two enabled apps, and writes what it sees to the in-app Logs. |
| 2026-11-27 | Leftover `xyz.dead8309.feature_experimental_rpc` source package renamed to `com.sandip.presly.feature_experimental_rpc`. |
| 2026-11-29 | New Discord-style design: stepped dark greys with blurple actions and green for on/online, grouped rounded cards, Discord-style toggles with a tick/cross (`theme/PreslyPalette.kt`, `common/components/DiscordUi.kt`). Home rebuilt as a profile card (banner, avatar, online dot, activity box) plus a grouped list of modes (`feature_home/LiveHero.kt`, `feature/Features.kt`, `Home.kt`). Material You and custom seed colours still take priority. No Discord logos or wordmarks are used. |
| 2026-11-29 | The Discord-logo fallback avatar was replaced with the Presly mark; new `presly_mark` drawable; the Home top bar shows the Presly mark. |
| 2026-11-29 | New live status read-out (`domain/status/RpcStatus.kt`, shown on the Apps RPC screen): usage access, detection service, app in front, Discord connection (connected, reconnecting, rejected and why). |
| 2026-11-29 | Redesign of the shared components and screens in the Discord style (switch bar, preference rows, hints, app and game rows, crash screen, setup cards, profile card, login button, theme) contributed by the project owner. |
| 2026-11-29 | Image problems no longer stop a presence: images are resolved with a 12 s limit and, on failure, the presence is sent without the image and the reason is logged (`PreslyRPC.safeResolve`). App detection falls back to the usage summary on phones that report no usage events (`AppDetectionService`). |
| 2026-11-30 | Fixed two compile errors in the redesigned crash screen (a missing `share` string and a missing `stringResource` import). |
| 2026-11-30 | Profile screen no longer calls the profile service with an empty user ID. The ID is recovered from the sign-in token if it was not saved; if the Kizzy profile service gives no usable answer, the profile is read from Discord directly (`/users/@me`) with the account's own token. Removed leftover files from an older merge (`xyz/` package copy, unused `Glass.kt`). Includes owner's fixes: crash-screen share call, missing imports, `chmod +x gradlew` step in `codemagic.yaml`. |
