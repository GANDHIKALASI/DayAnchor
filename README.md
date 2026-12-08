# DayAnchor

**A study timer that helps you stop scrolling and get back to what you opened your phone to do.**

DayAnchor is an Android focus app in development. Its first goal is selective protection. Instagram messages should stay usable when Reels are blocked, and a normal YouTube lecture should keep playing when Shorts are blocked. Whole-app blocking is a separate choice.

[Releases](https://github.com/GANDHIKALASI/DayAnchor/releases) · [Report an issue](https://github.com/GANDHIKALASI/DayAnchor/issues)

## Development status

DayAnchor is in active development on Android (minimum Android 8.0 / API 26, target API 35). The latest preview build is **`v0.3.0-preview.1`** ([Releases](https://github.com/GANDHIKALASI/DayAnchor/releases)). Selective Reels/Shorts protection (`DA-04`, `DA-05`), whole-app blocking (`DA-03`), Pomodoro/Strict Mode (`DA-06`, `DA-07`), Themes & Focus Audio (`DA-11`), Insights (`DA-08`), and Backup/Groups (`DA-12`, `DA-13`) are implemented, with selective Reels/Shorts & whole-app blocking tested on Xiaomi `24066PC95I` (Android 16, Instagram `457.0.0.55.73`, YouTube `21.47.483`). See [DAYANCHOR_PROGRESS.md](DAYANCHOR_PROGRESS.md) for the full 39-item feature inventory and verification status.

| Area | Status |
|---|---|
| Focus | Countdown timer implemented (`Today`, `Active Focus`); Pomodoro (`F03`), stopwatch & subjects planned |
| Protection | Selective Instagram Reels & YouTube Shorts closing + whole-app shield verified on Android 16 (`24066PC95I`) |
| Plan & Rules | Rule scopes (`Always on`, `Focus only`, `Scheduled`) implemented; Strict Mode (`B07`), YouTube Study Mode (`B09`), Website Blocking (`B10`–`B11`) planned |
| Progress & Experience | Local redacted event counter (`B12`); Themes & Focus Audio (`I06`–`I07`) and optional Focus Groups (`S01`–`S02`) planned |

### Screenshots (current Android build)

| Today | Active Focus | Plan | Progress |
|---|---|---|---|
| ![DayAnchor Today screen showing Countdown, Stopwatch, Pomodoro, Strict Mode, and Theme & Sound](docs/screenshots/today_v2_light.png) | ![DayAnchor Active Focus timer screen](docs/screenshots/active_focus_light.png) | ![DayAnchor Plan screen with recurring focus schedules](docs/screenshots/plan_light.png) | ![DayAnchor Progress screen with 7-day chart, streak, and screen time](docs/screenshots/progress_light.png) |

| Protection | Whole-app Shield |
|---|---|
| ![DayAnchor Protection screen showing Enforcement health and selective Reels & Shorts toggles](docs/screenshots/protection_light.png) | ![DayAnchor BlockedShieldActivity pausing a blocked app with remaining focus time](docs/screenshots/blocked_shield_light.png) |

## Install and check protection

1. Open [GitHub Releases](https://github.com/GANDHIKALASI/DayAnchor/releases). If a preview is available, read its installation notes and supported Android versions.
2. In DayAnchor, choose selective protection and enable the Android permission described in the app. Leave Instagram and YouTube out of the whole-app block list if you want to keep their ordinary features.
3. Test a Reel from an Instagram DM and a Short from YouTube. Separately check that you can open a conversation, search on YouTube and watch a normal video.

If a reproducible build isn't listed yet, follow development in the repository's [pull requests](https://github.com/GANDHIKALASI/DayAnchor/pulls).

## Privacy and compatibility

DayAnchor is designed to recognize supported app screens on-device, using Android accessibility information about the current screen. Reading messages and recording screens are outside that design. Supported viewers, app versions and Android devices will be documented as they are verified. An app update can change what DayAnchor can reliably recognize.

## Contributing and feedback

If a viewer stays open or a useful screen closes unexpectedly, open a [GitHub issue](https://github.com/GANDHIKALASI/DayAnchor/issues). Include your DayAnchor build, phone model, Android version, the affected app's version, your active blocking settings, and the steps that reproduce the issue. Keep message text and other personal information out of the report.
