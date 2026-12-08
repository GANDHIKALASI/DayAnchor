<div align="center">

<img src="docs/assets/dayanchor-banner.svg" alt="DayAnchor — Focus Timer and Selective Short-Form Video Blocker for Android" width="100%" />

<br /><br />

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-1E5C54?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+ (API 26-35)" />
  <img src="https://img.shields.io/badge/Release-v0.3.0--preview.1-D4653B?style=for-the-badge" alt="Preview v0.3.0-preview.1" />
  <img src="https://img.shields.io/badge/Unit%20Tests-37%2F37%20passing-2A7B62?style=for-the-badge" alt="37 of 37 Unit Tests Passing" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-172427?style=for-the-badge&logo=kotlin&logoColor=5CB8A9" alt="Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/Privacy-100%25%20Local--First-172427?style=for-the-badge" alt="100% Local-First Privacy" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-1E5C54?style=for-the-badge" alt="Apache 2.0 License" /></a>
</p>

<h3>Stop short-form video loops. Keep messages, search, and lectures open.</h3>

<p>
  <a href="https://github.com/GANDHIKALASI/DayAnchor/releases"><strong>Download Pre-release APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#quick-start"><strong>Quick Start</strong></a>
  &nbsp;·&nbsp;
  <a href="#screenshots"><strong>Screenshots</strong></a>
  &nbsp;·&nbsp;
  <a href="DAYANCHOR_PROGRESS.md"><strong>Roadmap &amp; Progress</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/GANDHIKALASI/DayAnchor/blob/docs/da-14-ios-feasibility/docs/IOS_FEASIBILITY_PLAN.md"><strong>iOS Feasibility</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/GANDHIKALASI/DayAnchor/issues"><strong>Report an Issue</strong></a>
</p>

> **Preview Build (`v0.3.0-preview.1`)** — DayAnchor is in active development for Android. The current GitHub Release is a **pre-release preview**, not a final stable release.

</div>

---

## Core Capabilities

<table>
  <tr>
    <td width="50%" valign="top">
      <h4>Selective Short-Form Protection</h4>
      Detects and closes <strong>Instagram Reels</strong> and <strong>YouTube Shorts</strong> viewers on-device while leaving DMs, search, and full-length lectures usable.
    </td>
    <td width="50%" valign="top">
      <h4>Focus Timer, Pomodoro &amp; Strict Mode</h4>
      Supports Countdown, Pomodoro intervals, Stopwatch, study subjects, and <strong>Strict Mode</strong> to prevent backing out mid-session.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h4>Schedules, Quotas &amp; Whole-App Shield</h4>
      Configure <code>Always on</code>, <code>Focus only</code>, or <code>Scheduled</code> rules, daily time quotas, YouTube Study Mode, Website Blocking, and an optional full-app shield.
    </td>
    <td width="50%" valign="top">
      <h4>Calm Experience &amp; Local Insights</h4>
      Includes 7-day screen-time insights, streaks, curated themes, procedural focus audio, a home-screen widget, and local JSON backup.
    </td>
  </tr>
</table>

---

## Selective Protection vs. Whole-App Blocking

Most blockers force an all-or-nothing tradeoff. DayAnchor separates **infinite-scroll video viewers** from the parts of an app you actually need:

| Scenario | Traditional App Blocker | DayAnchor |
|---|---|---|
| **Open Instagram to reply to a DM** | Entire app blocked | **Allowed** — DMs stay open; Reels viewer closes automatically |
| **Search YouTube for a lecture** | Entire app blocked | **Allowed** — Search &amp; normal videos play; Shorts viewer closes |
| **Need zero distractions for deep study** | Entire app blocked | **Optional Whole-App Shield** (`BlockedShieldActivity`) |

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
      <img src="docs/screenshots/today_v2_light.png" width="220" alt="DayAnchor Today screen showing Countdown, Stopwatch, Pomodoro, Strict Mode, and Theme and Sound controls" /><br />
      <sub><strong>Today</strong><br />Focus timer, Pomodoro, Strict Mode &amp; audio</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/active_focus_light.png" width="220" alt="DayAnchor Active Focus timer screen with countdown ring and pause/stop controls" /><br />
      <sub><strong>Active Focus</strong><br />Live session ring &amp; session controls</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/protection_light.png" width="220" alt="DayAnchor Protection screen showing Enforcement health and selective Reels and Shorts toggles" /><br />
      <sub><strong>Protection</strong><br />Enforcement health &amp; selective toggles</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/plan_light.png" width="220" alt="DayAnchor Plan screen showing recurring focus schedules and rule scopes" /><br />
      <sub><strong>Plan</strong><br />Recurring schedules &amp; rule scopes</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/progress_light.png" width="220" alt="DayAnchor Progress screen showing 7-day chart, streak, and screen time summary" /><br />
      <sub><strong>Progress</strong><br />7-day chart, streaks &amp; usage insights</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/blocked_shield_light.png" width="220" alt="DayAnchor BlockedShieldActivity pausing a blocked app with remaining focus time" /><br />
      <sub><strong>Whole-App Shield</strong><br />Optional full-app pause screen</sub>
    </td>
  </tr>
</table>

</div>

---

## Feature &amp; Verification Matrix

DayAnchor tracks 15 work packages in [DAYANCHOR_PROGRESS.md](DAYANCHOR_PROGRESS.md). Capabilities are categorized strictly by actual verification level:

| Tier | Capabilities | Evidence &amp; Scope |
|---|---|---|
| **Device-verified** | Selective **Instagram Reels** &amp; **YouTube Shorts** closing (`DA-04` partial, `DA-05`), **Whole-app blocking shield** (`DA-03`) | Verified on **Xiaomi `24066PC95I` (Android 16)** with **Instagram `457.0.0.55.73`** and **YouTube `21.47.483`** (`A03`–`A07`, `A09` passing) |
| **Implemented &amp; unit-tested** | Focus Timer, Pomodoro, Stopwatch &amp; Subjects (`DA-01`, `DA-06`), Recurring Schedules &amp; Quotas (`DA-02`), Strict Mode (`DA-07`), Insights &amp; Streaks (`DA-08`), YouTube Study Mode &amp; Website Blocking (`DA-10`), Themes &amp; Focus Audio (`DA-11`), Local Backup (`DA-12`), Optional Self-Hosted Focus Groups (`DA-13`) | Implemented in Kotlin / Jetpack Compose; **37/37 unit tests passing** (`./gradlew testDebugUnitTest`) |
| **Experimental / unverified** | **Facebook Reels** &amp; **Snapchat Spotlight** adapters (`DA-09`), multi-window check (`B08`) | Implemented and covered by unit tests (`ViewerAdaptersTest`), pending physical device testing; `A01`–`A02` (IG DM Reel links), `A08`, and `A10` are also pending live re-verification |
| **Planned / scoped** | **iOS &amp; iPadOS** Screen Time (`DA-14`) | Scoped in [IOS_FEASIBILITY_PLAN.md](https://github.com/GANDHIKALASI/DayAnchor/blob/docs/da-14-ios-feasibility/docs/IOS_FEASIBILITY_PLAN.md); no iOS build exists yet |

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

Licensed under the [Apache License, Version 2.0](LICENSE).
