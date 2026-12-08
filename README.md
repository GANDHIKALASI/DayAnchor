<div align="center">

<img src="docs/assets/dayanchor-banner.svg" alt="DayAnchor — Focus Timer and Selective Short-Form Video Blocker for Android" width="100%" />

<br /><br />

**Protect your study time by stopping short-form video feeds while keeping messages, search, and full-length lectures accessible.**

<p>
  <a href="https://github.com/GANDHIKALASI/DayAnchor/releases"><strong>Download Pre-release APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#quick-start"><strong>Quick Start</strong></a>
  &nbsp;·&nbsp;
  <a href="#screenshots"><strong>Screenshots</strong></a>
  &nbsp;·&nbsp;
  <a href="DAYANCHOR_PROGRESS.md"><strong>Roadmap &amp; Progress</strong></a>
  &nbsp;·&nbsp;
  <a href="docs/IOS_FEASIBILITY_PLAN.md"><strong>iOS Feasibility</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/GANDHIKALASI/DayAnchor/issues"><strong>Report an Issue</strong></a>
</p>

> **Preview Status (`v0.3.0-preview.1`)** — DayAnchor is in active development for **Android 8.0+ (API 26–35)**. The current GitHub Release is a **pre-release preview**, not a stable release.

</div>

---

## Why DayAnchor?

Most focus blockers force an all-or-nothing choice: lock yourself out of an entire app, or leave infinite-scroll feeds wide open. DayAnchor separates **short-form video viewers** from the tools you actually opened the app to use.

| Scenario | Traditional App Blocker | DayAnchor |
|---|---|---|
| **Open Instagram to reply to a friend's DM** | Entire app blocked | **Allowed** — DMs stay usable; Reels viewer closes automatically |
| **Search YouTube for a lecture or tutorial** | Entire app blocked | **Allowed** — Search & normal videos play; Shorts viewer closes |
| **Need zero distractions during deep study** | Entire app blocked | **Optional Whole-App Shield** (`BlockedShieldActivity`) |

```mermaid
flowchart LR
    A["App Window Event"] --> B["On-Device Accessibility Service"]
    B -->|"Reels / Shorts Viewer"| C["Close Viewer & Return"]
    B -->|"Whole-App Block Rule"| D["BlockedShieldActivity"]
    B -->|"DMs, Search, Normal Video"| E["Stay Accessible"]
```

> [!NOTE]
> Leave Instagram and YouTube **unchecked** in the whole-app block list if you only want selective Reels/Shorts protection. App updates from third-party platforms can change UI trees and affect selective detection.

---

## Screenshots

<div align="center">

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/today_v2_light.png" width="230" alt="DayAnchor Today screen showing Countdown, Stopwatch, Pomodoro, Strict Mode, and Theme and Sound controls" /><br />
      <sub><strong>Today</strong> — Focus timer, Pomodoro, Strict Mode &amp; audio</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/active_focus_light.png" width="230" alt="DayAnchor Active Focus timer screen with countdown ring and pause/stop controls" /><br />
      <sub><strong>Active Focus</strong> — Live session ring &amp; controls</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/protection_light.png" width="230" alt="DayAnchor Protection screen showing Enforcement health and selective Reels and Shorts toggles" /><br />
      <sub><strong>Protection</strong> — Enforcement health &amp; selective toggles</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/plan_light.png" width="230" alt="DayAnchor Plan screen showing recurring focus schedules and rule scopes" /><br />
      <sub><strong>Plan</strong> — Recurring schedules &amp; rule scopes</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/progress_light.png" width="230" alt="DayAnchor Progress screen showing 7-day chart, streak, and screen time summary" /><br />
      <sub><strong>Progress</strong> — 7-day chart, streaks &amp; usage</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/blocked_shield_light.png" width="230" alt="DayAnchor BlockedShieldActivity pausing a blocked app with remaining focus time" /><br />
      <sub><strong>Whole-App Shield</strong> — Optional full-app pause screen</sub>
    </td>
  </tr>
</table>

</div>

---

## Feature & Verification Matrix

DayAnchor tracks 15 work packages in [DAYANCHOR_PROGRESS.md](DAYANCHOR_PROGRESS.md). Everything below is categorized strictly by what has been verified:

| Tier | Capabilities | Evidence &amp; Scope |
|---|---|---|
| **Device-verified** | Selective **Instagram Reels** &amp; **YouTube Shorts** closing (`DA-04` partial, `DA-05`), **Whole-app blocking shield** (`DA-03`) | Tested on **Xiaomi `24066PC95I` (Android 16)** with **Instagram `457.0.0.55.73`** and **YouTube `21.47.483`** (`A03`–`A07`, `A09` passing) |
| **Implemented &amp; unit-tested** | Focus Timer, Pomodoro, Stopwatch &amp; Subjects (`DA-01`, `DA-06`), Recurring Schedules &amp; Quotas (`DA-02`), Strict Mode (`DA-07`), Insights &amp; Streaks (`DA-08`), YouTube Study Mode &amp; Website Blocking (`DA-10`), Themes &amp; Focus Audio (`DA-11`), Local Backup (`DA-12`), Optional Self-Hosted Focus Groups (`DA-13`) | Implemented in Kotlin / Jetpack Compose; **37/37 unit tests passing** (`./gradlew testDebugUnitTest`) |
| **Experimental / unverified** | **Facebook Reels** &amp; **Snapchat Spotlight** adapters (`DA-09`), multi-window check (`B08`) | Implemented and covered by unit tests (`ViewerAdaptersTest`), pending physical device testing; `A01`–`A02` (IG DM Reel links), `A08`, and `A10` are also pending live re-verification |
| **Planned / scoped** | **iOS &amp; iPadOS** Screen Time (`DA-14`) | Architectural feasibility plan in [docs/IOS_FEASIBILITY_PLAN.md](docs/IOS_FEASIBILITY_PLAN.md); no iOS build exists yet |

---

## Quick Start

### 1. Install or Build

<details open>
<summary><strong>Option A — Install the Pre-release APK (Fastest)</strong></summary>

1. Download the APK from [GitHub Releases (`v0.3.0-preview.1`)](https://github.com/GANDHIKALASI/DayAnchor/releases).
2. Allow **Install unknown apps** for your browser or file manager if prompted by Android, then install.

</details>

<details>
<summary><strong>Option B — Build from Source (JDK 17 or 21, Android SDK 26–36)</strong></summary>

```bash
git clone https://github.com/GANDHIKALASI/DayAnchor.git
cd DayAnchor
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

</details>

### 2. Permissions

| Permission | Required? | Purpose |
|---|---|---|
| **Accessibility Service** | Required for protection | Reads active window package &amp; viewer nodes **on-device** to close Reels/Shorts or show the whole-app shield |
| **Usage Access** | Optional | Powers screen-time and app-usage charts on the **Progress** tab |
| **Notifications (`POST_NOTIFICATIONS`)** | Optional (Android 13+) | Shows active focus timer and enforcement status notifications |

### 3. Verify Selective Protection in 60 Seconds

1. Open **Protection** in DayAnchor and enable the Accessibility Service when prompted.
2. Enable **Instagram Reels** and/or **YouTube Shorts** under selective protection.
3. **Test blocking:** Open YouTube and tap **Shorts** — DayAnchor should close the Shorts viewer and return you to the previous screen.
4. **Test pass-through:** Search YouTube and play a normal landscape video, or open Instagram DMs — both should stay open.
5. **Turn off anytime:** Toggle the selective switch off in **Protection**, or disable DayAnchor's Accessibility Service in Android Settings.

---

## Privacy &amp; Local-First Design

- **100% on-device detection:** Window inspection runs locally in memory only to recognize supported short-form video viewers. DayAnchor does not read message contents, record your screen, or upload browsing history.
- **Redacted local diagnostics:** Local event counters store only redacted counts and service health state—never personal text or media.
- **Optional self-hosted Focus Groups:** All timers, schedules, and insights stay on your device by default. Only if you explicitly opt in to Focus Groups does DayAnchor sync room state with the self-hosted endpoint you configure (`POST /api/v1/rooms/sync`).

---

## Contributing &amp; Feedback

Pull requests are welcome! Before submitting changes, please run:

```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

If a Reels/Shorts viewer stays open, or a normal screen closes unexpectedly, please [open an issue](https://github.com/GANDHIKALASI/DayAnchor/issues) with the details below (do **not** include private messages or personal information):

<details>
<summary><strong>Issue report checklist</strong></summary>

- **DayAnchor build / commit:** e.g. `v0.3.0-preview.1`
- **Device &amp; Android version:** e.g. Xiaomi `24066PC95I`, Android 16
- **Affected app &amp; version:** e.g. Instagram `457.0.0.55.73` or YouTube `21.47.483`
- **Active DayAnchor settings:** selective toggles, whole-app block list, and rule scope (`Always on`, `Focus only`, `Scheduled`)
- **Reproduction steps:** exact taps that caused the unexpected behavior

</details>

---

## License

No `LICENSE` file has been added to this repository yet. All rights remain with the repository author until an open-source license is chosen and committed.
