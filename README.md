<div align="center">

<img src="branding/logo.png" alt="Presly logo" width="140" height="140" />

# Presly

**Be present.** A Discord Rich Presence manager for Android, written in Kotlin.

[![License: GPL v3](https://img.shields.io/badge/license-GPL%20v3-02052A?style=flat-square)](License)
![Platform](https://img.shields.io/badge/Android-8.0%2B-02052A?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-02052A?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-02052A?style=flat-square&logo=jetpackcompose&logoColor=white)
[![PRs welcome](https://img.shields.io/badge/PRs-welcome-02052A?style=flat-square)](#contributing)

[Features](#features) · [Quick start](#quick-start) · [How it works](#how-it-works) · [Project layout](#project-layout) · [FAQ](#faq) · [Credits](#credits)

</div>

> **Presly is a fork of [Kizzy](https://github.com/dead8309/Kizzy)** by **[dead8309](https://github.com/dead8309)**. They did the hard work, so
> please star the original. See [Credits](#credits) and [NOTICE.md](NOTICE.md).

<!-- Add screenshots once you have them:
<p align="center">
  <img src="docs/screenshots/home.png" width="230" />
  <img src="docs/screenshots/custom.png" width="230" />
  <img src="docs/screenshots/settings.png" width="230" />
</p>
-->

## What is Presly?

Presly sets a custom **Discord Rich Presence** (the "Playing…" line on your profile) from your Android phone. It runs on your own account,
keeps working with the Discord app closed, and needs **no root**.

## Features

- **Custom RPC:** write your own name, details and state, add images (from a link or from your phone), set timestamps, and **save, load and share**
  your configs.
- **Apps RPC:** shows the app you are currently using.
- **Media RPC:** shows what is playing, using Android's media notification access.
- **Console RPC:** pick a console game from a catalogue.
- **Experimental RPC:** extra presence modes under test.
- **Quick access:** a Quick Settings tile and launcher shortcuts to start and stop your presence.
- **Sign in inside the app** with your Discord account.
- **Your own image host:** use the built-in image service, or switch to Imgur with your own client ID.
- **Self-healing connection:** reconnects automatically, resumes your session, and puts your presence back if Discord clears it.
- **Logs and a crash screen** to help you report problems.

## Quick start

> The full guide, with troubleshooting, is in **[SETUP.md](SETUP.md)**.

```bash
git clone https://github.com/Sandipeyy/presly.git
cd presly
./gradlew assembleDebug
```

You need Android Studio, JDK 17 and the Android SDK (platform 36). The APK appears in `app/build/outputs/apk/debug/`. It runs on Android 8.0 (API 26)
or newer. You can also build in the cloud with Codemagic: see SETUP.md.

## How it works

```
 ┌───────────┐  every few seconds  ┌──────────────────┐   your token   ┌───────────┐
 │ Sources   │ ──────────────────▶ │ Presence service │ ─────────────▶ │  Discord  │
 │ custom,   │                     │  (foreground)    │    gateway     └───────────┘
 │ app, media│                     └──────────────────┘
 └───────────┘                              ▲
        ▲                                   │ settings
        │ permissions            ┌──────────────────┐
        └─────────────────────── │   Compose UI     │
                                 └──────────────────┘
```

A foreground service reads the source you chose and sends your activity to Discord's gateway. The gateway client lives in the `gateway` module and
each kind of presence has its own `feature_*` module.

## Project layout

| Module | What it holds |
| --- | --- |
| `app` | The application, navigation and launcher setup |
| `gateway` | Discord gateway client and the Rich Presence payload |
| `domain`, `data` | Models, use cases, repositories, networking |
| `theme`, `color`, `common/*` | Material theme, colours, shared UI, resources, preferences, navigation |
| `feature_rpc_base` | The services every presence type shares (foreground service, app detection, media listener, Quick Settings tile) |
| `feature_custom_rpc`, `feature_apps_rpc`, `feature_media_rpc`, `feature_console_rpc`, `feature_experimental_rpc` | The presence types |
| `feature_home`, `feature_settings`, `feature_profile`, `feature_about`, `feature_logs`, `feature_startup`, `feature_crash_handler` | Screens |
| `build-logic` | Gradle convention plugins |
| `branding/` | Logo and brand notes |

## FAQ

**Does it need my Discord password?** You sign in on Discord's own login page inside the app. Presly keeps the resulting token on your phone.

**Is my account safe?** Using a token this way is not officially supported by Discord and could put your account at risk. Use an alternate account if you can.

**Why does Android block the install?** Play Protect can block apps that ask for sensitive permissions (such as notification access) when you install them
from a browser or file manager. See the troubleshooting table in [SETUP.md](SETUP.md) for ways around it.

**Does it work with Discord closed?** Yes, it connects to Discord's gateway itself.

**Where does my data go?** See [PRIVACY.md](PRIVACY.md). In short: Discord, the original Kizzy image service, optionally Imgur, and GitHub for update checks. There is no analytics.

**How do updates work?** Presly checks this repository's latest release. Releases are tagged like `1.0`, `1.1`, `2.0` (no `v`).

## Contributing

Contributions are welcome: bug fixes, translations, docs and features.

1. Fork the repo and create a branch (`git checkout -b fix/short-name`).
2. Follow [SETUP.md](SETUP.md) to build, and make sure `./gradlew assembleDebug` passes.
3. Keep each pull request focused on one change.
4. Keep the existing copyright notices in the files you touch.

Anything you contribute is released under the GPL v3, like the rest of the project.

## Credits

- **[dead8309](https://github.com/dead8309)** and the Kizzy contributors: the original app that Presly is built on.
- **[himyjan](https://github.com/himyjan/Kizzy-Enhanced)** (Kizzy Enhanced) and **[YuuzuTH](https://github.com/YuuzuTH/Kizzy)**: the gateway resilience ideas behind Presly's reconnecting connection.
- The in-app **About → Credits** screen lists the original contributors, and [NOTICE.md](NOTICE.md) records what changed in this fork.

## Disclaimer

> **Warning**
> Presly connects to Discord with your account token. This is not officially supported by Discord and could put your account at risk. Use an alternate
> account if you can, and only download Presly from this repository. Presly is an independent project and is **not affiliated with, endorsed by, or
> sponsored by Discord Inc.**

## Licence

[GNU General Public License v3.0](License). Copyright belongs to the original authors and contributors of Kizzy and to the Presly contributors. Anything
built from this code must stay open source under the same licence.
