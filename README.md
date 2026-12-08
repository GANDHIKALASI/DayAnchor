# DayAnchor

**Protect your study time by stopping short-form video feeds while keeping messages, search, and full-length lectures accessible.**

> **Development Status — Preview (`v0.3.0-preview.1`)**
> DayAnchor is in active development for **Android 8.0+ (API 26–35)**. The latest downloadable build is a **pre-release preview** ([`v0.3.0-preview.1`](https://github.com/GANDHIKALASI/DayAnchor/releases)), not a stable release.

[Pre-release APK](https://github.com/GANDHIKALASI/DayAnchor/releases) · [Setup & Build](#setup-and-verification) · [Privacy](#privacy-and-local-first-design) · [Roadmap & Progress](DAYANCHOR_PROGRESS.md) · [iOS Feasibility](docs/IOS_FEASIBILITY_PLAN.md) · [Report an Issue](https://github.com/GANDHIKALASI/DayAnchor/issues)

---

## Selective Protection vs. Whole-App Blocking

Most blockers lock you out of an entire app. DayAnchor separates **short-form video feeds** from the parts of an app you still need:

- **Selective Reels & Shorts Protection:** Uses on-device Android Accessibility inspection to detect and close Reels or Shorts viewers automatically—so you can still reply to Instagram DMs, search YouTube, or watch a full-length lecture.
- **Whole-App Blocking (`BlockedShieldActivity`):** An optional, separate shield that pauses an entire app during active focus sessions or schedules.

> [!NOTE]
> App updates can change view hierarchies and affect selective detection. Only leave Instagram or YouTube out of the whole-app block list if you want their non-feed features to remain accessible.

---

## Feature & Verification Status

DayAnchor tracks 15 work packages across [DAYANCHOR_PROGRESS.md](DAYANCHOR_PROGRESS.md). Capabilities are grouped below by actual verification level:

| Status | Capabilities | Details |
|---|---|---|
| **Device-verified** | Selective Instagram Reels & YouTube Shorts closing (`DA-04` partial, `DA-05`), Whole-app blocking shield (`DA-03`) | Verified on **Xiaomi `24066PC95I` (Android 16)** with **Instagram `457.0.0.55.73`** and **YouTube `21.47.483`** (`A03`–`A07`, `A09` passing) |
| **Implemented & unit-tested** | Focus Timer, Pomodoro, Stopwatch & Subjects (`DA-01`, `DA-06`), Recurring Schedules & Quotas (`DA-02`), Strict Mode (`DA-07`), Insights & Streaks (`DA-08`), YouTube Study Mode & Website Blocking (`DA-10`), Themes & Focus Audio (`DA-11`), Local Backup (`DA-12`), Optional Self-Hosted Focus Groups (`DA-13`) | Implemented in Android codebase; **37/37 unit tests passing** via `./gradlew testDebugUnitTest` |
| **Experimental / unverified** | Facebook Reels & Snapchat Spotlight adapters (`DA-09`), multi-window check (`B08`) | Implemented and unit-tested (`ViewerAdaptersTest`), but not yet verified on physical devices; `A01`–`A02` (Instagram DM Reel links), `A08`, and `A10` are also pending live re-verification |
| **Planned / scoped** | iOS & iPadOS Screen Time (`DA-14`) | Architectural feasibility scoped in [docs/IOS_FEASIBILITY_PLAN.md](docs/IOS_FEASIBILITY_PLAN.md); no iOS build exists yet |

---

## Screenshots

Captured from the current Android debug build:

| Today | Active Focus | Protection |
|---|---|---|
| ![DayAnchor Today screen showing Countdown, Stopwatch, Pomodoro, Strict Mode, and Theme and Sound controls](docs/screenshots/today_v2_light.png) | ![DayAnchor Active Focus timer screen with countdown ring and pause/stop controls](docs/screenshots/active_focus_light.png) | ![DayAnchor Protection screen showing Enforcement health and selective Reels and Shorts toggles](docs/screenshots/protection_light.png) |

| Plan | Progress | Whole-App Shield |
|---|---|---|
| ![DayAnchor Plan screen showing recurring focus schedules and rule scopes](docs/screenshots/plan_light.png) | ![DayAnchor Progress screen showing 7-day chart, streak, and screen time summary](docs/screenshots/progress_light.png) | ![DayAnchor BlockedShieldActivity pausing a blocked app with remaining focus time](docs/screenshots/blocked_shield_light.png) |

---

## Setup and Verification

### Option A: Install the Pre-release APK

1. Download the APK from [GitHub Releases (`v0.3.0-preview.1`)](https://github.com/GANDHIKALASI/DayAnchor/releases).
2. Allow installing unknown apps for your browser or file manager if prompted by Android, then install the APK.

### Option B: Build from Source

Requires **JDK 17 or 21** and the Android SDK (`minSdk 26`, `targetSdk 35`, `compileSdk 36`).

```bash
git clone https://github.com/GANDHIKALASI/DayAnchor.git
cd DayAnchor
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Permissions Explained

- **Accessibility Service (Required for selective protection & shield):** Inspects the active window's package and viewer nodes on-device to detect Reels/Shorts or launch the whole-app shield.
- **Usage Access (Optional):** Enables screen-time and app-usage insights on the **Progress** tab.
- **Notifications (`POST_NOTIFICATIONS`, Android 13+, Optional):** Displays active focus timer and enforcement status notifications.

### Turning Protection On/Off & Quick Verification

1. Open **Protection** in DayAnchor and enable the Accessibility Service when prompted.
2. Toggle **Instagram Reels** and/or **YouTube Shorts** under selective protection (keep Instagram and YouTube *unchecked* in whole-app blocking if you only want to block short-form feeds).
3. **Verify blocking:** Open YouTube and tap **Shorts** — DayAnchor should close the Shorts viewer and return you to the previous screen.
4. **Verify selective pass-through:** Open YouTube search and play a normal landscape video, or open Instagram DMs — both should stay usable.
5. **Turn off:** Toggle the selective switch off in **Protection** (or disable DayAnchor's Accessibility Service in Android Settings) to immediately allow Shorts/Reels again.

---

## Privacy and Local-First Design

- **On-device detection:** Screen inspection happens locally in memory to identify supported short-form video viewers. DayAnchor does not read message contents, record your screen, or upload browsing history.
- **Redacted local diagnostics:** Local event counters record only redacted counts and health checks (no personal text or media).
- **Optional self-hosted Focus Groups:** If you opt in to Focus Groups, DayAnchor syncs room state only with the self-hosted endpoint you configure (`POST /api/v1/rooms/sync`). By default, all timers, schedules, and insights stay strictly on your device.

---

## Reporting Issues & Contributing

If a Reels/Shorts viewer stays open, or a normal screen closes unexpectedly, please [open an issue](https://github.com/GANDHIKALASI/DayAnchor/issues) with:

1. DayAnchor version or commit hash
2. Phone model and Android version (e.g., Xiaomi `24066PC95I`, Android 16)
3. Affected app and its exact version (e.g., Instagram `457.0.0.55.73`)
4. Active DayAnchor settings (selective toggles, whole-app block list, rule scope)
5. Step-by-step reproduction steps (do not include private messages or personal data)

Contributions via pull requests are welcome. Please run `./gradlew testDebugUnitTest assembleDebug --no-daemon` before submitting changes, and check [DAYANCHOR_PROGRESS.md](DAYANCHOR_PROGRESS.md) for current priorities.

---

## License

No `LICENSE` file has been added to this repository yet. All rights remain with the repository author until an open-source license is chosen and committed.
