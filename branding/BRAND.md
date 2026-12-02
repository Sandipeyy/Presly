# Presly brand and design system

- Name: **Presly**. Tagline: "Be present."
- Mark: a white lowercase "p" shaped like a friendly face (`logo.png`, `icon-512.png`, in the app as `presly_mark`). Launcher icon and splash use it on brand navy `#02052A`.

## Look: Discord-style
- **Surfaces (dark):** `#1E1F22` screen, `#2B2D31` cards, `#313338` raised, `#383A40` highest. Light mode: `#F2F3F5` screen with white cards.
- **Actions:** blurple `#5865F2`. **On / online:** green `#23A559`. **Danger:** `#DA373C`.
- **Layout:** a profile card with banner, avatar and status dot; settings-style groups (one rounded card, rows split by thin dividers, small uppercase group labels).
- **Toggle:** a small pill, green when on, grey when off, white thumb with a tick or cross.
- **Corners:** 8dp controls, 12 to 16dp cards.
- **Type:** Google Sans (bundled). Discord's own typeface, gg sans, is proprietary and not used.
- **Motion:** quick (150 ms) colour and thumb slides, content fades, cards that resize smoothly. Nothing loops.
- **Not used:** Discord's logo or wordmark. Presly is independent and not affiliated with Discord.

## In code
- Colour tokens and shapes: `theme/src/main/java/com/sandip/presly/ui/theme/PreslyPalette.kt`
- Toggle and group label: `common/components/src/main/java/com/sandip/presly/ui/components/DiscordUi.kt`
