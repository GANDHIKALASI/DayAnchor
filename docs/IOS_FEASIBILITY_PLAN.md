# DayAnchor iOS & iPadOS Feasibility and Scoped Plan (`DA-14` / `S05`)

**Status:** Scoped feasibility plan (P7). Requires macOS + Xcode + Apple Developer Program + Family Controls entitlement approval for implementation and device verification.

## 1. Entitlement & Platform Gates

| Requirement | Apple Framework / Entitlement | Gate & Constraint |
|---|---|---|
| App & category shielding | `FamilyControls` + `ManagedSettings` (`com.apple.developer.family-controls`) | **Requires explicit Apple approval** for App Store / TestFlight distribution. Development testing on a personal device works only after enabling the capability in Xcode with a paid Apple Developer account. |
| Schedules & usage thresholds | `DeviceActivity` (`DeviceActivityMonitor` extension) | Runs in a sandboxed App Extension with strict memory limits (~5–6 MB); shares state with the main app via an App Group (`UserDefaults` / SQLite in shared container). |
| Custom shield UI | `ShieldConfiguration` + `ShieldAction` extensions | Renders a system-controlled shield overlay when a shielded app or web domain is opened. |
| Widgets & Live Activities | `WidgetKit` + `ActivityKit` | Home-screen / Lock-screen daily goal widgets (`I04`) and active focus timer Live Activities (`F09` equivalent). |

## 2. Feature Parity Matrix (Android vs. iOS / iPadOS)

| Capability | Feature IDs | iOS / iPadOS Support | Notes & Platform Limits |
|---|---|---|---|
| Timers, Pomodoro, Subjects, Goal, History | `F01`–`F05`, `F10` | **Full parity** | SwiftUI + SwiftData / SQLite + `ActivityKit` Live Activity for ongoing timer. |
| Schedules, Snooze, Strict Mode | `F06`–`F08`, `B07` | **Full parity** | `DeviceActivitySchedule` + `ManagedSettingsStore.shield.applications`. Strict Mode locks in-app edits; system emergency/Screen Time passcode controls remain intact. |
| Whole-app & Daily quota shielding | `B01`, `B06` | **Supported (with entitlement)** | `FamilyActivityPicker` (opaque `ApplicationToken`s — Apple does not expose raw bundle IDs of other apps) + `DeviceActivityEvent` thresholds. |
| Website & Adult-site filtering | `B10`, `B11` | **Supported** | `ManagedSettings.webContent` (`autoFilter` for adult content, `blockedByFilter`, or `specific(Set<WebDomainToken>)` allowlist) and/or Safari Content Blocker extension. |
| YouTube Study Mode | `B09` | **In-app curated player only** | Curated study channels rendered in an in-app `WKWebView` / YouTube embed player; cannot modify the standalone YouTube iOS app's UI. |
| **In-app Reels / Shorts viewer interception** | `B02`, `B03`, `B04`, `B13` | **NOT SUPPORTED by public iOS APIs** | iOS has **no** cross-app UI-tree inspection equivalent to Android's `AccessibilityService`. DayAnchor on iOS must never claim selective Reels/Shorts closing inside the official Instagram, YouTube, Facebook, or Snapchat apps; users on iOS choose whole-app shielding or in-app Study Mode instead. |
| Themes, Focus Audio, Stamps, Backup, Groups | `I06`–`I08`, `F11`, `I04`–`I05`, `S01`–`S04` | **Full parity** | `AVAudioEngine` PCM synthesis, SwiftData + JSON schema v1 backup compatibility, and self-hosted Focus Groups API (`POST /api/v1/rooms/sync`). |

## 3. Proposed Xcode Target Architecture (When macOS / Entitlement Ready)

1. `DayAnchorApp` (SwiftUI, iOS 17+ / iPadOS 17+, shared App Group container)
2. `DayAnchorMonitorExtension` (`DeviceActivityMonitor` — applies/clears `ManagedSettingsStore` shields at schedule & quota boundaries)
3. `DayAnchorShieldConfig` (`ShieldConfigurationDataSource` — branded DayAnchor shield copy)
4. `DayAnchorShieldAction` (`ShieldActionDelegate` — safe return / emergency exit handling)
5. `DayAnchorWidgets` (`WidgetKit` + `ActivityKit` Live Activity)

## 4. P7 Exit Gate (Before Announcing iOS Parity)

- [ ] `com.apple.developer.family-controls` entitlement approved by Apple for distribution.
- [ ] Physical iPhone + iPad test evidence for `FamilyActivityPicker`, `DeviceActivityMonitor` schedule start/end, `ManagedSettings.webContent` filtering, and `ActivityKit` Live Activity.
- [ ] Public README & App Store metadata explicitly state that selective in-app Reels/Shorts closing is Android-only, while iOS provides whole-app/category shielding, website filtering, and in-app YouTube Study Mode.
