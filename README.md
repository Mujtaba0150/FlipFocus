<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/icon-dark.png" />
    <img src="docs/images/icon-light.png" width="96" alt="FlipFocus icon" />
  </picture>
</p>

<h1 align="center">FlipFocus</h1>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-blue" alt="License: GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 or newer" />
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose with Material 3" />
</p>

A free, open-source focus timer for Android: pick how long to focus, put your phone face
down, and let it count. Pick it up too early and the session fails.

No accounts, no ads, and no internet permission: everything stays on your phone.

## How it works

1. Choose a length and a category, then tap **Start**.
2. Put the phone face down within 5 seconds. The timer starts counting. If you don't, nothing
   is lost: the session just doesn't start, and the app tells you why.
3. If you pick it up, you have 10 seconds to put it back, and the timer stops while it's up.
   Put it back in time and it carries on where it left off. Otherwise the session fails and
   isn't logged. If you like, the phone beeps and buzzes harder each second until it's back.
4. When the time is up, the phone lets you know. The session is saved to your history, with
   how long you focused and how many times you picked the phone up.

Only time spent face down counts. The seconds the phone is up, paused or waiting to be put
back are never added to your focus time.

**When it can't fail.** In **Freehand**, and in **Overtime** once the target is reached,
there's no target left to fail: picking the phone up ends the session straight away and saves
the time so far. There's no 10-second countdown.

**Pausing.** A paused session ignores the phone entirely. When you resume, you have 5 seconds
to put it face down again; if you don't, it simply stays paused. If pausing is too tempting,
**No pause** mode hides the Pause button, so a session can't be paused.

**Phone calls.** On Android 12 and later, a call pauses the session: once it's answered, or
while it rings if you've picked the phone up to see who it is. Voice and video calls in other
apps count too. When the call ends, put the phone back down within 5 seconds to carry on.
This works in No pause mode as well. Older Android versions can't tell the app about calls
without the phone-state permission, so there a call counts as a pickup.

**Giving up and ending.** **Give up** abandons a session and saves nothing. **End** stops a
session that can no longer fail (Freehand, or Overtime past the target) and saves it.

"Face down" means the screen facing the floor: the phone can tilt a little without counting
as a pickup, so a slightly uneven table is fine. On phones with a proximity sensor, the screen
also has to be covered, as it is lying on a table, so holding the phone upside down to use it
counts as picking it up.

## Features

**Sessions**
- **Countdown:** quick-pick times or any length up to 999 minutes.
- **Pomodoro:** focus rounds with short and long breaks, from presets or your own plan.
  During a break you can use your phone freely; the next round starts when you flip it back.
  Each break can be made 5 minutes longer once.
- **Freehand:** no target; it counts until you pick the phone up.
- **Overtime:** keep counting after the target until you pick the phone up.
- Countdown and Pomodoro each have their own menu in Settings, for their presets, the
  defaults new sessions start with, and their Quick Settings tile.
- **Pause**, or **No pause** mode, which hides the Pause button so a session can't be paused.
- **Do Not Disturb** while face down, switched back off afterwards.
- **Categories** for what you're focusing on, and notes on each session.

**While it runs**
- A notification with Pause / Resume, Give up or End, and during a break Skip break and
  +5 min.
- An optional lock-screen view, like a music player's.
- Optional warning beeps and vibration after a pickup, separate from the end-of-session
  sound, getting stronger until the phone is back down. They play even on silent.

**Stats**
- **Streaks:** days in a row with any focus, and your best run. A day only breaks the streak
  once it's over, so today counts as soon as you focus.
- **Daily goal:** a target for each day of the week, or none on days off. Today's progress
  shows on the Timer screen. The goal streak counts days in a row that met their goal; days
  without one are skipped, not breaks. Changing your goals never re-judges past days.
- **Milestones:** total hours (1 to 1,000), day streaks (3 to 365), sessions saved (1 to
  1,000) and goal streaks (3 to 100), celebrated when you reach them and listed in
  Settings, with the date each was reached.
- **Consistency grid:** every day of the past year, shaded by how long you focused, with
  dots on days that met their goal and, if you like, a ring on the 1st of each month. Five
  layouts: the last 17 weeks, one strip of 52 weeks, two half-year strips, twelve month
  calendars, or "Year in pixels" (a row per month). Tap a day for its total, sessions,
  longest session, pickups, when you started and stopped, and time by category.
- **First day of the week:** Monday, Saturday, Sunday, or whatever your language uses. The
  grid, the month calendars and the weekly snapshot all follow it.
- **Snapshot:** a day, week or month at a time, compared with the one before. A day shows
  focus hour by hour; a week or month shows each day. Swipe back through them, or tap the
  date to jump straight to one.
- **Insights** for the shown period: number of sessions, average and longest session,
  average pickups, your best weekday and peak hour, and time by category.
- **History:** every session, which you can edit (date and time, minutes, pickups, category
  and notes) or delete. A Pomodoro's rounds are grouped into one card that opens to show
  each round.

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

## Built with

- **Kotlin** and **Jetpack Compose**, with **Material 3** and its dynamic colour.
- **Room** for the session history, and **DataStore** for settings.
- **Glance** for the home-screen widgets.
- A foreground service that keeps the timer running, and the accelerometer and proximity
  sensor to tell when the phone is face down.
- A **baseline profile**, so a fresh install starts and scrolls smoothly.

No analytics, ads or network libraries.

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

## Screenshots

<p align="center">
  <img src="docs/screenshots/timer.png" width="200" alt="The Timer screen in Countdown mode" />
  <img src="docs/screenshots/pomodoro.png" width="200" alt="The Timer screen in Pomodoro mode" />
  <img src="docs/screenshots/stats.png" width="200" alt="The Stats screen" />
  <img src="docs/screenshots/settings.png" width="200" alt="The Settings screen" />
</p>

## Privacy

FlipFocus has no internet permission and collects nothing. What it stores, and why it asks
for each permission, is in [PRIVACY.md](PRIVACY.md).

## Contributing

Bug reports and feature ideas are welcome through the issue templates. For pull requests,
the template asks what the problem is, why this approach, and what changed.

## Inspiration

- [FaceDown](https://github.com/arekbauer/FaceDown), by arekbauer: the flip-to-focus idea.
  FlipFocus is an independent, open-source take on it.
- [Tomato](https://github.com/nsh07/Tomato), by nsh07: an open-source Pomodoro timer, and
  the design FaceDown's look was inspired by.

## License

FlipFocus is free software, licensed under the
[GNU General Public License v3.0](LICENSE).
