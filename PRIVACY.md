# Privacy

_Draft. Check it against the code before you publish a release, and keep it up to date._

## The short version
- Presly runs on your phone. Your settings, saved presence configs and Discord token are stored on your device.
- Presly has **no accounts, no ads, no analytics and no crash-reporting service**.
- It talks to Discord to set your presence, and to a few services for specific features (listed below), only when you use them.

## Your Discord account and token
Presly signs in to Discord inside the app and connects to Discord's gateway with your account token, the same way the original Kizzy
does. The token is stored on your device and sent only to Discord. Treat it like a password and never share it. This is not
officially supported by Discord and could put your account at risk: use an alternate account if you can.

## What Presly connects to
- **Discord** (`discord.com`, `gateway.discord.gg`, `cdn.discordapp.com`, `media.discordapp.net`): to sign in, set your presence and show avatars and images.
- **The original Kizzy service** (`kizzy-api.cjjdxhdjd.workers.dev`, run by dead8309): when you use an image from a link or from your phone, the
  image (or its link) is sent there so Discord can show it. It is also used for the list of console games, for looking up a user, and for the
  contributors list on the Credits screen. You can change the address in `gradle.properties` (`BASE_URL`) if you run your own.
- **Imgur** (`api.imgur.com`): only if you switch on "use Imgur" in the settings and give your own Imgur client ID. Your images then go to Imgur instead.
- **GitHub** (`api.github.com`): to check this project's releases for updates.

## Kept on your phone only
Your presence settings, saved and shared configs, preferences, logs and Discord token stay on your phone. Backups made by Android follow your
device's own backup settings.

## Changes
If this policy changes, the new version is published in this repository.
