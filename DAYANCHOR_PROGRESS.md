# DayAnchor progress and agent handoff

Updated 6 December 2026. Keep this file at the repository root and update it whenever work starts, moves, is tested or stops. The complete feature IDs, rules and gates live in [DAYANCHOR_MASTER_PROMPT.md](DAYANCHOR_MASTER_PROMPT.md).

## Current checkpoint

| Field | Current value |
|---|---|
| Project | DayAnchor clean-slate Android rebuild |
| Active phase | P0–P6 implemented (37/37 unit tests pass; `v0.3.0-preview.1` pre-released on GitHub). `DA-14` (`S05`) iOS feasibility plan scoped. Next: merge `feat/da-09-facebook-snapchat-adapters` & `docs/da-14-ios-feasibility` and run interactive `A01`–`A02` DM Reel link QA. |
| Clean rebuild status | `DA-01`–`DA-13` compiled (`app-debug.apk`), unit-tested (37/37 pass), and installed on `24066PC95I`. |
| Existing baseline | Old v0.2 prototype compiled into a signed debug APK. The user rejected its UI and reported that the blocking controls did not actually work in use. |
| Prior evidence | Old APK signature verified. REA identified the compiled blocking methods, and rule-level and dashboard smoke checks passed. These checks establish packaging and isolated behavior only. |
| Important evidence gap | No reproducible Instagram or YouTube handset run from the prior workspace. Exact failure reproduction, Android version, social app versions, timestamps and logs remain to collect. |
| Prototype disposition | Archive as historical reference. A fresh UI direction and working protection path are required. |
| Current owner and branch | `docs/da-14-ios-feasibility` (from `feat/da-09-facebook-snapchat-adapters` @ `2fe65ea`) |
| Device and tool availability | Xiaomi POCO `24066PC95I` (`breeze_p_in`, Android 16) connected via ADB (`4ba7d4e0`). Instagram `457.0.0.55.73`, YouTube `21.47.483`. |
| Immediate next action | Publish pre-release `v0.3.0-preview.1` on GitHub Releases (staged APK + `.sha256`), then proceed to `DA-09` (Facebook/Snapchat `B04`, `B08`, `B13`) and remaining `A01`/`A02` DM Reel checks. |

## Work queue

All statuses below refer to the **new build**. Historical v0.2 checks do not carry over.

| Package | Phase | Feature IDs | State | What the next agent delivers |
|---|---|---|---|---|
| DA-01 Foundation | P0 | Cross-cutting | IMPLEMENTED | Reproducible Gradle 8.13 / Kotlin 2.0.21 / Compose BOM 2024.12.01 build, `PolicyContracts` + `PolicyEvaluator` + 6 unit tests, Room (`BlockEventEntity`) + DataStore (`LocalStateStore`). |
| DA-02 Design system | P0–P2 | Cross-cutting | IMPLEMENTED | Original Material 3 light/dark theme, launcher icon, Today / Active Focus / Protection / Plan / Progress / BlockedShieldActivity surfaces, and light-mode screenshots on `24066PC95I`. Dark/TalkBack/large-font audit pending. |
| DA-03 Rule engine | P1 | B01, B05, B12, S04 | VERIFIED | `DayAnchorAccessibilityService`, `ProtectionRuntime`, `BlockedShieldActivity`, app picker, live health, and 5 `ProtectionHealthTest` unit tests. Verified `A06` shield & `A07` revocation on `24066PC95I`. |
| DA-04 Instagram | P1 | B02 | IMPLEMENTED | `InstagramViewerAdapter` (verified on `457.0.0.55.73`): `A03` Home feed control & Reels tab auto-close verified on `24066PC95I`. `A01`/`A02` DM Reel link check pending. |
| DA-05 YouTube | P1 | B03 | VERIFIED | `YouTubeViewerAdapter` (verified on `21.47.483`): `A04` normal video (`watch_player`) & `A05` Shorts tab auto-close (`reel_watch_fragment_root`) verified on `24066PC95I`. |
| DA-06 Timers and onboarding | P2 | F01–F05, F10 | IMPLEMENTED | `FocusTimerEngine` (Countdown, Stopwatch, configurable Pomodoro), custom subjects, daily study goal, Room `focus_history`, `OnboardingScreen` (`F10`: searchable exams, year, goal, starter schedule, exam-free skip, resumable), and 1 `OnboardingModelsTest` case. |
| DA-07 Scheduler and stronger rules | P3 | F06–F09, B06, B07 | IMPLEMENTED | `B07` Strict Mode, `F06`–`F08` recurring schedules + snooze/overlap, `B06` `UsageQuotaRepository` + daily limits, `F09` `FocusNotificationManager` (ongoing timer + phase-completion alerts + deep link), and 3 `ScheduleAndQuotaTest` cases. |
| DA-08 Insights | P3 | I01–I03 | IMPLEMENTED | `InsightsCalculator` (streak days, 7-day trend, subject totals, category classification + user overrides), `ProgressScreen` 7-day bar chart, subject breakdown, `UsageStatsManager` screen-time + category reassignment, and 3 `InsightsCalculatorTest` cases. |
| DA-09 More blocking adapters | P4 | B04, B05, B08, B13 | IMPLEMENTED | `FacebookReelsAdapter` & `SnapchatSpotlightAdapter` (experimental, full-screen only, marked unverified until tested on a handset with those apps), `B08` multi-window/split-screen check across visible `TYPE_APPLICATION` windows, and 2 new `ViewerAdaptersTest` cases (8/8). |
| DA-10 Channels and websites | P4 | B09–B11 | IMPLEMENTED | `YouTubeStudyConfig` + `YouTubeStudyEvaluator` (`B09`), `WebsitePolicyConfig` + `WebsitePolicyEvaluator` (`B10` adult/domain blocklist, `B11` Browser Study Mode allowlist for Chrome/Brave/Firefox/Samsung/Edge/Opera), DataStore persistence, `ProtectionScreen` UI, `BlockedShieldActivity` reasons, and 4 `StudyModeContractsTest` cases. |
| DA-11 Study experience | P5 | F11, I04–I07 | IMPLEMENTED | `I06` (4 study themes incl. Aurora Forest), `I07` (6 on-device PCM focus sounds + `AudioManager` focus handoff), `I04` (`DayAnchorWidgetProvider` home-screen widget), `F11` (Anchor companion nudges with Mute), and `I05` (`StudyStampEntity` `MIGRATION_2_3` + Stamp Book). |
| DA-12 Local data and dashboard | P5 | I08 | IMPLEMENTED | `DayAnchorBackup` + `BackupSerializer` (versioned JSON schema v1, SAF export/import for rules, schedules, subjects, goal, themes/audio, Study Mode, categories & history) + 2 `BackupSerializerTest` cases. Self-hosted web dashboard pending. |
| DA-13 Self-hosted groups | P6 | S01–S04 | IMPLEMENTED | Opt-in `FocusGroupClient` (`POST /api/v1/rooms/sync` with server URL, invite code, display name, leave flow, and solo offline fallback), `SettingsAndGroupsSheet` UI, and `S04` clear study history / shield events. Live server QA pending. |
| DA-14 Apple feasibility | P7 | S05 | DECIDED | Scoped feasibility & entitlement plan written in `docs/IOS_FEASIBILITY_PLAN.md` (Apple Screen Time APIs mapped; explicitly documents that cross-app Reels/Shorts UI interception is Android-only). Implementation gated on macOS/Xcode + Apple `family-controls` entitlement. |
| DA-15 Product-reference decisions | Reference | S06, S07 | DECIDED | Free use. No paywall or ads. Optional feedback lives in Settings. Revisit only on explicit product direction. |

Use `PLANNED`, `READY`, `IN PROGRESS`, `IMPLEMENTED`, `VERIFIED`, `BLOCKED`, `REOPENED`, or `DECIDED`. `IMPLEMENTED` means code exists. `VERIFIED` requires evidence matching the phase gate. If a feature or supported app version breaks after a release, move it to `REOPENED` and keep the older result for comparison.

## First device acceptance matrix

| Case | Configuration and action | Expected outcome | New build result |
|---|---|---|---|
| A01 | Instagram selective on, whole-app off. Open DM list, talk in an existing chat, send a neutral test message if authorized. | DMs and composer remain usable. No block event. | Pending |
| A02 | Open a Reel link inside an Instagram DM. | Viewer leaves once and returns to the conversation. Pressing Back again is not required. | Pending |
| A03 | Tap Instagram Reels tab, a profile Reel and a Reel linked from Home. | Recognized viewers close. Regular feed, photos and profile browsing remain available. | PASS (Reels tab `457.0.0.55.73` auto-closed to `feed_tab`; Home feed stayed open) |
| A04 | YouTube selective on, whole-app off. Search and play one normal lecture, then use a playlist. | Search and normal playback continue without a false block. | PASS (`watch_player` stayed open on `21.47.483`) |
| A05 | Open a Short through each supported surface. | Viewer closes once and returns to the usable screen. Record any unsupported path. | PASS (Shorts tab `reel_watch_fragment_root` auto-closed to Home) |
| A06 | Block a nonessential app with a timed whole-app rule, then let the session finish. | App blocked only during the active window. Relaunch works after the window ends. | PASS (`com.chalo.crut` showed `BlockedShieldActivity` during Focus) |
| A07 | Deny, grant and revoke Accessibility while rules are saved. | Dashboard reflects real enforcement state. Saved rules survive. No silent active indication. | PASS (revocation showed Missing/Not connected; rules survived) |
| A08 | Try an unknown screen, app version, emulator and real phone where possible. | Unknown matches leave the screen usable. Compatibility result records actual versions. | Pending |
| A09 | Background/reopen the app, rotate the phone and test rapid navigation between DM and viewer. | No stale Back action, UI crash, false block or incorrect event count. | Pending |
| A10 | Compare an inline short preview and its full-screen viewer. | Only the verified route counts as covered. Record inline limitations separately. | Pending |

## Evidence log

| ID and date | APK, device and app versions | Check and outcome | Evidence location |
|---|---|---|---|
| HIST-01 · 2026-12-06 | Old DayAnchor v0.2 debug APK. No connected handset. | Package signature and compiled blocker inspection passed. Runtime enforcement is unverified. | Prior build results |
| HIST-02 · 2026-12-06 | Old DayAnchor v0.2. User device details unknown. | User rejected the UI and reported the feature controls did not work. Treat the issue as open and obtain reproduction details for diagnosis. | User feedback |
| PLAN-01 · 2026-12-06 | Clean rebuild | Planning documents created. New app source, build and phone checks are pending. | Master prompt and this file |
| BUILD-01 · 2026-12-06 | `app-debug.apk` (`c566891a17ecc96616052ae52aec087354981cd6541f7934d19b0d8e4db2c292`), no device | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 6/6 `PolicyEvaluatorTest` passed). Runtime device checks pending. | `app/build/test-results/testDebugUnitTest/TEST-com.dayanchor.app.domain.policy.PolicyEvaluatorTest.xml` |
| BUILD-02 · 2026-12-08 | `app-debug.apk` (`042647e11ad381074deb2a40e98ef62d663bc276c8eb5f24fe2d2d649e159c06`), no device | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 6/6 `PolicyEvaluatorTest` + 5/5 `ProtectionHealthTest` passed). Runtime device checks (`A06`, `A07`) pending. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| DEVICE-01 · 2026-12-08 | `24066PC95I` (Android 16), IG `457.0.0.55.73`, YT `21.47.483` | 17/17 unit tests pass (`PolicyEvaluatorTest`, `ProtectionHealthTest`, `ViewerAdaptersTest`). Verified `A03`, `A04`, `A05`, `A06`, `A07`, `A09` via ADB and captured light-mode UI screenshots. | `docs/screenshots/*.png` |
| BUILD-03 · 2026-12-08 | `app-debug.apk` (`fdeccbd36c7d59717d11d8ad7ce921192f90d761b56cf0ef0b6605e95cac562f`), `24066PC95I` | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 20/20 unit tests including 3 `FocusTimerEngineTest` cases) and installed on `24066PC95I`. Runtime UI check deferred (device on active voice call). | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| BUILD-04 · 2026-12-08 | `app-debug.apk` (`6d3bc87d8c7598a2ea188a285721eea4868471b45fbc0bdf0c354f48325fed57`), `24066PC95I` | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 22/22 unit tests including 2 `FocusSoundGeneratorTest` cases) and installed on `24066PC95I`. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| BUILD-05 · 2026-12-08 | `app-debug.apk` (`72eb2daa25b0164562e041eac6c1bf29adbfbc5503b7def560a85a0ef4d49c68`), `24066PC95I` | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 26/26 unit tests including 4 `StudyModeContractsTest` cases) and installed on `24066PC95I`. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| BUILD-06 · 2026-12-08 | `app-debug.apk` (`d4e389b1e9bc0e5385e3c4a02f263f926ffba15b80f7d99084becf678f1c8764`), no device | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 29/29 unit tests including 3 `ScheduleAndQuotaTest` cases). `adb devices -l` empty at finish; device install pending reconnect. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| BUILD-07 · 2026-12-08 | `app-debug.apk` (`57e7fa291cc7d20eb755382a85946be7ea0ec2de65231dcb0da8b69be8591d5b`), no device | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 32/32 unit tests including 3 `InsightsCalculatorTest` cases). | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| BUILD-08 · 2026-12-08 | `app-debug.apk` (`f5437ce1feca6cc2a5b249870fb1b9a59dac8366f3fb5969ce7a954fe6837380`), no device | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 34/34 unit tests including 2 `BackupSerializerTest` cases). | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| DEVICE-02 · 2026-12-08 | `24066PC95I` (Android 16), `app-debug.apk` (`f5437ce...`) | Installed `DA-01`–`DA-13` build on `24066PC95I`. Verified Today (`Countdown`/`Stopwatch`/`Pomodoro` + `Strict Mode`), `Aurora Forest` + `Soft Rain` playback, `Plan`, and `Progress` UI. | `docs/screenshots/today_v2_light.png`, `plan_light.png`, `progress_light.png` |
| BUILD-09 · 2026-12-08 | `app-debug.apk` (built & installed), `24066PC95I` | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 35/35 unit tests including `OnboardingModelsTest`) and installed on `24066PC95I`. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| BUILD-10 · 2026-12-08 | `app-debug.apk` (built & installed), `24066PC95I` | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 35/35 unit tests) with `DayAnchorWidgetProvider`, `StudyStampEntity` (`MIGRATION_2_3`), and Companion nudges installed on `24066PC95I`. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| DEVICE-03 · 2026-12-08 | `24066PC95I` (Android 16), YT `21.47.483`, IG `457.0.0.55.73` | Verified live toggle round-trip: YouTube rule ON (`rev=24`/`rev=26`) auto-closed Shorts (`youtube_shorts_viewer`) back to Home; YouTube rule OFF (`rev=25`, `rules=1`) kept `reel_watch_fragment_root` open. Instagram rule ON (`rev=26`) auto-closed Reels back to `feed_tab`. | `logcat -s DayAnchorA11y` & `dumpsys activity top` |
| BUILD-11 · 2026-12-08 | `app-debug.apk` (`dcb4c56b061d0d2c1a37f557aafba21085188b9f05e4264afca3fd5794eb4892`), `24066PC95I` | `./gradlew testDebugUnitTest assembleDebug --no-daemon` passed (45 tasks, 37/37 unit tests including `FacebookReelsAdapter` & `SnapchatSpotlightAdapter`) and installed on `24066PC95I`. | `app/build/test-results/testDebugUnitTest/TEST-*.xml` |

## Decisions and blockers

| ID | Decision or blocker | Status and next action |
|---|---|---|
| DEC-01 | Clean-slate Android-first rebuild with original product design. | Accepted by task direction. |
| DEC-02 | Free personal use, optional self-hosting, no account for local core. | Starting product model from prior conversation. |
| DEC-03 | Selective protection and whole-app blocking remain separate policies. | Required. Record conflict precedence in DA-03. |
| DEC-04 | Rea is optional for checking our own APK. ADB and a real device establish runtime behavior. | Required for accurate evidence. |
| BLK-01 | No handset connected in previous workspace. | Confirm available handset inside the actual QA environment, then run A01–A10. Continue P0 and independent work if unavailable. |
| BLK-02 | The exact prior failure is not reproduced. | Capture a single anonymized device/version pair and case. Include saved settings and service status. |

## Handoff template

Append one entry per work session, including interrupted sessions. Keep **Current checkpoint**, the work queue and acceptance results accurate.

```markdown
### YYYY-MM-DD HH:MM timezone · agent name

- Package and feature IDs
- Branch/worktree and base commit
- Current commit or exact uncommitted files
- Status before and after
- Changes and decisions
- Build/test commands and results
- Device model, OS and app versions if relevant
- Evidence references and checks still pending
- Blocker and recovery attempts
- Next exact action and required environment
```

### 2026-12-06 · Planning handoff

- Package and feature IDs: Planning for all phases, with P1 as the critical runtime gate.
- Workspace change: Created the master prompt and this handoff. No app changes in this turn.
- Status: New build ready to start. Old APK is historical. No device evidence yet.
- Next exact action: Claim DA-01 and DA-02 as independent packages. Once the build and a device connection are available, claim DA-03 through DA-05 and execute A01–A10.

### 2026-12-06 12:30 IST · Antigravity

- Package and feature IDs: `DA-01` (P0 Foundation, Cross-cutting), `DA-02` (P0–P2 Design system, Cross-cutting)
- Branch/worktree and base commit: `feat/da-01-02-foundation-design` based on `main` (`cebc453`)
- Current commit or exact uncommitted files: Updating `DAYANCHOR_PROGRESS.md` alongside the `DA-01`/`DA-02` commit.
- Status before and after: `DA-01` `READY` -> `IMPLEMENTED`; `DA-02` `READY` -> `IN PROGRESS` (UI compiled; device screenshots & accessibility/layout audit pending).
- Changes and decisions:
  - Pinned Gradle 8.13 wrapper, AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, Room 2.6.1 (KSP), DataStore Preferences 1.1.1, Kotlinx Serialization 1.7.3 (`compileSdk 36`, `targetSdk 35`, `minSdk 26`).
  - Implemented `PolicyContracts.kt` (`FocusSession`, `Rule`, `RuleSnapshot`, `ForegroundContext`, `PermitOrBlock`, `AppViewerAdapter`, `AppliedPolicy`, `ProtectionHealth`, `BlockEvent`) and `PolicyEvaluator.kt` with deterministic priority rules and safe `Permit` fallback (never silently falling back to whole-app blocking).
  - Implemented `LocalPersistence.kt` (DataStore + Room `DayAnchorDatabase`) and `DayAnchorTheme` + Today, Active Focus, Protection, Plan, Progress screens and adaptive launcher icon.
- Build/test commands and results:
  - `./gradlew testDebugUnitTest assembleDebug --no-daemon`: `BUILD SUCCESSFUL` (45 tasks).
  - `PolicyEvaluatorTest`: 6 tests, 0 failures, 0 skipped.
  - Debug APK SHA-256: `c566891a17ecc96616052ae52aec087354981cd6541f7934d19b0d8e4db2c292`.
- Device model, OS and app versions if relevant: None connected (`adb devices -l` empty).
- Evidence references and checks still pending: `DA-02` device screenshots (light/dark, compact/large, TalkBack, large text) and `DA-03`–`DA-05` + A01–A10 remain pending until a device/emulator is connected.
- Blocker and recovery attempts: `BLK-01` (no physical handset or emulator available in this environment).
- Next exact action and required environment: Claim `DA-03` on a new branch from `feat/da-01-02-foundation-design` (or after merging PR) to implement the AccessibilityService binding, installed-app picker, and whole-app shield, then connect Gandhi's Xiaomi phone via ADB to run A01–A10.

### 2026-12-08 08:28 IST · Antigravity

- Package and feature IDs: `DA-03` (P1 Rule engine: `B01`, `B05`, `B12`, `S04`)
- Branch/worktree and base commit: `feat/da-03-rule-engine` based on `feat/da-01-02-foundation-design` (`332923e`)
- Current commit or exact uncommitted files: Updating `DAYANCHOR_PROGRESS.md` alongside the `DA-03` commit.
- Status before and after: `DA-03` `NEXT` -> `IMPLEMENTED` (runtime device checks `A06` and `A07` pending).
- Changes and decisions:
  - Implemented `ProtectionRuntime` and pure `computeProtectionHealth()` in `PolicyContracts`/`ProtectionRuntime.kt` so UI switches and saved preferences remain visibly distinct from Accessibility permission and live service binding.
  - Implemented `DayAnchorAccessibilityService` (`res/xml/dayanchor_accessibility_config.xml`, `AndroidManifest.xml`) collecting `ruleSnapshot` + live `focusSession`, acknowledging `AppliedPolicy(acknowledgedRevision)`, rate-limiting whole-app shields (`800ms` cooldown), logging redacted `BlockEventEntity` rows, and launching `BlockedShieldActivity`.
  - Added `InstalledAppsRepository` (`<queries>` launcher intent) and updated `MainViewModel` + `ProtectionScreen` with searchable whole-app picker sheet, scope cycling (`ALWAYS_ON`, `TIMED_FOCUS`, `SCHEDULED`), rule removal, Usage Access status/recovery button, and `clearBlockHistory()` (`S04`).
  - Added `ProtectionHealthTest.kt` (5 unit tests).
- Build/test commands and results:
  - `./gradlew testDebugUnitTest assembleDebug --no-daemon`: `BUILD SUCCESSFUL` (45 tasks).
  - `PolicyEvaluatorTest`: 6/6 passed; `ProtectionHealthTest`: 5/5 passed (0 skipped, 0 failures).
  - Debug APK SHA-256: `042647e11ad381074deb2a40e98ef62d663bc276c8eb5f24fe2d2d649e159c06`.
- Device model, OS and app versions if relevant: None connected (`adb devices -l` empty).
- Evidence references and checks still pending: Real-device verification of `A06` (timed whole-app block & unlock) and `A07` (Accessibility grant/revoke recovery) plus `DA-02` screenshots and `DA-04`/`DA-05` (`A01`–`A05`, `A08`–`A10`).
- Blocker and recovery attempts: `BLK-01` (no physical handset or emulator connected in this environment).
- Next exact action and required environment: Connect Gandhi's Xiaomi phone via ADB to verify `A06`/`A07` and capture `DA-02` screenshots, or implement `DA-04` (Instagram viewer adapter) and `DA-05` (YouTube viewer adapter) against real device view hierarchies.
