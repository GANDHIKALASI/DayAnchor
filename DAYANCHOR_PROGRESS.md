# DayAnchor progress and agent handoff

Updated 6 December 2026. Keep this file at the repository root and update it whenever work starts, moves, is tested or stops. The complete feature IDs, rules and gates live in [DAYANCHOR_MASTER_PROMPT.md](DAYANCHOR_MASTER_PROMPT.md).

## Current checkpoint

| Field | Current value |
|---|---|
| Project | DayAnchor clean-slate Android rebuild |
| Active phase | P0 ready to start. P1 blocking proof is the first outcome gate. |
| Clean rebuild status | Planned. No new code was built in the planning turn. |
| Existing baseline | Old v0.2 prototype compiled into a signed debug APK. The user rejected its UI and reported that the blocking controls did not actually work in use. |
| Prior evidence | Old APK signature verified. REA identified the compiled blocking methods, and rule-level and dashboard smoke checks passed. These checks establish packaging and isolated behavior only. |
| Important evidence gap | No reproducible Instagram or YouTube handset run from the prior workspace. Exact failure reproduction, Android version, social app versions, timestamps and logs remain to collect. |
| Prototype disposition | Archive as historical reference. A fresh UI direction and working protection path are required. |
| Current owner and branch | Unassigned. The next agent records both when claiming a work package. |
| Device and tool availability | Fresh rebuild setup unconfirmed. A physical Xiaomi phone is the proposed validation target. Use ADB only when a device is connected and authorized. |
| Immediate next action | Establish fresh Android scaffolding and a device baseline. In parallel, produce a small original design direction and a working protection test screen. Then verify B02 and B03 against actual apps before expanding compatibility. |

## Work queue

All statuses below refer to the **new build**. Historical v0.2 checks do not carry over.

| Package | Phase | Feature IDs | State | What the next agent delivers |
|---|---|---|---|---|
| DA-01 Foundation | P0 | Cross-cutting | READY | Reproducible Android build, module/package layout, contracts, local persistence decision and test harness. Record toolchain versions and initial commit. |
| DA-02 Design system | P0–P2 | Cross-cutting | READY | Original UI direction and implementation for Today, Active Focus and Protection. Include permissions, offline and failure states and capture real screen evidence. |
| DA-03 Rule engine | P1 | B01, B05, B12, S04 | NEXT | Durable policy, app picker, live permission/service health, rule-revision acknowledgement and whole-app enforcement. |
| DA-04 Instagram | P1 | B02 | NEXT | Test ordinary feed and DMs as controls, then Reels from the tab, profile, Home and a DM. Capture actual Back destination and leave chat typing available. |
| DA-05 YouTube | P1 | B03 | NEXT | Test normal search, regular playback and playlists, then Shorts from tab, Home shelf, search and links. Record the return destination. |
| DA-06 Timers and onboarding | P2 | F01–F05, F10 | PLANNED | Countdown, stopwatch, sessions, Pomodoro, subjects, study goals, and resumable onboarding. |
| DA-07 Scheduler and stronger rules | P3 | F06–F09, B06, B07 | PLANNED | Multiple schedules, strict commitment, timers at boundaries, daily quotas, alarm and notification behavior, and recovery after interruptions. |
| DA-08 Insights | P3 | I01–I03 | PLANNED | App usage, editable buckets, focus history, streaks and subject charts wired to real data. |
| DA-09 More blocking adapters | P4 | B04, B05, B08, B13 | PLANNED | Verify Facebook and Snapchat separately, custom rules, inline coverage and supported multi-window behavior. Document any unavailable protection. |
| DA-10 Channels and websites | P4 | B09–B11 | PLANNED | Channel-curated video view, browser study allowlist, redirect enforcement, custom domains and opt-in website categories. |
| DA-11 Study experience | P5 | F11, I04–I07 | PLANNED | Nudges, themes, accessible sounds, local photo stamps and home-screen widget. |
| DA-12 Local data and dashboard | P5 | I08 | PLANNED | Backup/restore, import/export versions and local-data dashboard. |
| DA-13 Self-hosted groups | P6 | S01–S04 | PLANNED | Optional identity/sync, private invitations, rooms, presence, leaderboards, reactions and deletion. |
| DA-14 Apple feasibility | P7 | S05 | PLANNED | Entitlement and platform checks, followed by a scoped iOS/iPad plan. |
| DA-15 Product-reference decisions | Reference | S06, S07 | DECIDED | Free use. No paywall or ads. Optional feedback lives in Settings. Revisit only on explicit product direction. |

Use `PLANNED`, `READY`, `IN PROGRESS`, `IMPLEMENTED`, `VERIFIED`, `BLOCKED`, `REOPENED`, or `DECIDED`. `IMPLEMENTED` means code exists. `VERIFIED` requires evidence matching the phase gate. If a feature or supported app version breaks after a release, move it to `REOPENED` and keep the older result for comparison.

## First device acceptance matrix

| Case | Configuration and action | Expected outcome | New build result |
|---|---|---|---|
| A01 | Instagram selective on, whole-app off. Open DM list, talk in an existing chat, send a neutral test message if authorized. | DMs and composer remain usable. No block event. | Pending |
| A02 | Open a Reel link inside an Instagram DM. | Viewer leaves once and returns to the conversation. Pressing Back again is not required. | Pending |
| A03 | Tap Instagram Reels tab, a profile Reel and a Reel linked from Home. | Recognized viewers close. Regular feed, photos and profile browsing remain available. | Pending |
| A04 | YouTube selective on, whole-app off. Search and play one normal lecture, then use a playlist. | Search and normal playback continue without a false block. | Pending |
| A05 | Open a Short through each supported surface. | Viewer closes once and returns to the usable screen. Record any unsupported path. | Pending |
| A06 | Block a nonessential app with a timed whole-app rule, then let the session finish. | App blocked only during the active window. Relaunch works after the window ends. | Pending |
| A07 | Deny, grant and revoke Accessibility while rules are saved. | Dashboard reflects real enforcement state. Saved rules survive. No silent active indication. | Pending |
| A08 | Try an unknown screen, app version, emulator and real phone where possible. | Unknown matches leave the screen usable. Compatibility result records actual versions. | Pending |
| A09 | Background/reopen the app, rotate the phone and test rapid navigation between DM and viewer. | No stale Back action, UI crash, false block or incorrect event count. | Pending |
| A10 | Compare an inline short preview and its full-screen viewer. | Only the verified route counts as covered. Record inline limitations separately. | Pending |

## Evidence log

| ID and date | APK, device and app versions | Check and outcome | Evidence location |
|---|---|---|---|
| HIST-01 · 2026-12-06 | Old DayAnchor v0.2 debug APK. No connected handset. | Package signature and compiled blocker inspection passed. Runtime enforcement is unverified. | Prior build results |
| HIST-02 · 2026-12-06 | Old DayAnchor v0.2. User device details unknown. | User rejected the UI and reported the feature controls did not work. Treat the issue as open and obtain reproduction details for diagnosis. | User feedback |
| PLAN-01 · 2026-12-06 | Clean rebuild | Planning documents created. New app source, build and phone checks are pending. | Master prompt and this file |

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
