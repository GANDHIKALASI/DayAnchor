# DayAnchor

**A study timer that helps you stop scrolling and get back to what you opened your phone to do.**

DayAnchor is an Android focus app in development. Its first goal is selective protection. Instagram messages should stay usable when Reels are blocked, and a normal YouTube lecture should keep playing when Shorts are blocked. Whole-app blocking is a separate choice.

[Releases](https://github.com/GANDHIKALASI/DayAnchor/releases) · [Report an issue](https://github.com/GANDHIKALASI/DayAnchor/issues)

## Development status

DayAnchor is being rebuilt. The selective blocking behavior described here is the target for real-device testing. Check the release notes for confirmed support, setup requirements and known limitations before relying on a build.

| Area | Planned experience |
|---|---|
| Focus | Countdown, stopwatch and configurable Pomodoro sessions |
| Protection | Close recognized Reels and Shorts viewers, or block an entire app when you choose |
| Plan | Scheduled focus time and daily app limits |
| Progress | A daily goal, tagged sessions and study history |

Current-build screenshots will be added after the new interface is ready for review.

## Install and check protection

1. Open [GitHub Releases](https://github.com/GANDHIKALASI/DayAnchor/releases). If a preview is available, read its installation notes and supported Android versions.
2. In DayAnchor, choose selective protection and enable the Android permission described in the app. Leave Instagram and YouTube out of the whole-app block list if you want to keep their ordinary features.
3. Test a Reel from an Instagram DM and a Short from YouTube. Separately check that you can open a conversation, search on YouTube and watch a normal video.

If a reproducible build isn't listed yet, follow development in the repository's [pull requests](https://github.com/GANDHIKALASI/DayAnchor/pulls).

## Privacy and compatibility

DayAnchor is designed to recognize supported app screens on-device, using Android accessibility information about the current screen. Reading messages and recording screens are outside that design. Supported viewers, app versions and Android devices will be documented as they are verified. An app update can change what DayAnchor can reliably recognize.

## Contributing and feedback

If a viewer stays open or a useful screen closes unexpectedly, open a [GitHub issue](https://github.com/GANDHIKALASI/DayAnchor/issues). Include your DayAnchor build, phone model, Android version, the affected app's version, your active blocking settings, and the steps that reproduce the issue. Keep message text and other personal information out of the report.
