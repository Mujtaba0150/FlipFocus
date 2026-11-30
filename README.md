# FaceDown OSS

A free, open-source focus timer for Android: pick how long to focus, put your phone face
down, and let it count. Pick it up too early and the session fails.

No accounts, no ads, and no internet permission: everything stays on your phone.

<p align="center">
  <img src="docs/screenshots/timer.png" width="200" alt="The Timer screen in Countdown mode" />
  <img src="docs/screenshots/pomodoro.png" width="200" alt="The Timer screen in Pomodoro mode" />
  <img src="docs/screenshots/stats.png" width="200" alt="The Stats screen" />
  <img src="docs/screenshots/settings.png" width="200" alt="The Settings screen" />
</p>

## How it works

1. Choose a length and a category, then tap **Start**.
2. Put the phone face down within 5 seconds. The timer starts counting.
3. If you pick it up, you have 10 seconds to put it back. Otherwise the session fails and
   isn't logged.
4. When the time is up, the phone lets you know. The session is saved to your history.

## Features

**Sessions**
- **Countdown:** quick-pick times or any length up to 999 minutes.
- **Pomodoro:** focus rounds with short and long breaks, from presets or your own plan.
  During a break you can use your phone freely; the next round starts when you flip it back.
  Each break can be made 5 minutes longer once.
- **Freehand:** no target; it counts until you pick the phone up.
- **Overtime:** keep counting after the target until you pick the phone up.
- **Pause**, or **No pause** mode, where lifting the phone never pauses or fails the session.
- **Do Not Disturb** while face down, switched back off afterwards.
- **Categories** for what you're focusing on, and notes on each session.

**While it runs**
- A notification with Pause / Resume, Give up or End, and during a break Skip break and
  +5 min.
- An optional lock-screen view, like a music player's.

**Stats**
- Streaks, a daily goal for each day of the week, and milestones.
- A consistency grid, day, week and month charts, an hour-by-hour chart and insights.
- Full history: edit or delete sessions. A Pomodoro's rounds are grouped into one card.

**Around the phone**
- Home-screen widgets: Focus countdown, Pomodoro, Today's focus, Focus streak and
  Consistency grid.
- Two Quick Settings tiles, one for a Countdown and one for a Pomodoro.
- Reminders: a daily reminder (always, only if you haven't focused yet, or only if the goal
  isn't reached) and a streak-at-risk warning.
- Automation: apps like Tasker can start a session and follow the timer. See
  [docs/automation.md](docs/automation.md).

**Your data**
- Backup and restore as JSON, export to CSV, and an optional automatic backup to a folder you
  pick (for example one synced by Nextcloud or Google Drive).

**Look and feel**
- Material 3, with light, dark and pure-black themes, your wallpaper's colours (Material
  You) or an accent of your choice, several palette styles, and a wavy, solid or dashed
  timer ring.
- An introduction and a guided tour on first launch. The introduction can be replayed from
  Settings.

<p align="center">
  <img src="docs/screenshots/widget.png" width="200" alt="The Pomodoro widget on a home screen" />
</p>

## Requirements

Android 8.0 (API 26) or newer, with an accelerometer.

## Building

You need JDK 17 and the Android SDK (API 35). Then:

```sh
./gradlew :app:assembleDebug         # build a debug APK
./gradlew :app:installDebug          # build and install it on a connected device
./gradlew :app:testDebugUnitTest     # run the unit tests
```

Debug builds are much slower than release builds, especially their animations. To judge how
smooth the app is, use the `benchmark` build: it's optimised like a release but signed with
the debug key, so it installs over a debug build and keeps its data.

```sh
./gradlew :app:installBenchmark
```

Release builds are signed with a throwaway key kept in the repo, so that anyone can build and
install one. It is not a key to publish with; see
[app/keystore/README.md](app/keystore/README.md).

The code is organised as described in [docs/architecture.md](docs/architecture.md).

## Privacy

FaceDown OSS has no internet permission and collects nothing. What it stores, and why it asks
for each permission, is in [PRIVACY.md](PRIVACY.md).

## Contributing

Bug reports and feature ideas are welcome through the issue templates. For pull requests,
the template asks what the problem is, why this approach, and what changed.

## License

FaceDown OSS is free software, licensed under the
[GNU General Public License v3.0](LICENSE).
