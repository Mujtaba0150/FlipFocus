# Architecture

FlipFocus is a single-module Android app (`app/`) written in Kotlin with Jetpack Compose.
A second module, `baselineprofile/`, generates the baseline profile that makes a fresh
install start and scroll smoothly.

All code lives under `app/src/main/kotlin/dev/focusdown/app/`.

## The layers

```
ui/ ─────────┐                       widget/, tile/, automation/
             ├─► service/ (the running timer) ─► domain/engine/
reminders/ ──┘          │
                        └─► data/ (database, settings, sensor, backup)
domain/model/, domain/stats/  ← plain Kotlin, used by every layer
```

### `domain/`: the rules, with no Android in them

- **`engine/FocusTimerEngine`** runs one session as a state machine. It reads the phone's
  orientation and moves through the phases in `model/TimerPhase`: waiting to start, running,
  the grace period after a pickup, paused, and failed or completed. Its clock and sensor are
  passed in, so the tests can drive it.
- **`engine/PomodoroController`** runs a Pomodoro on top of the engine: each round is one
  engine session, with the break timer between rounds. `PomodoroPlan` describes the rounds and
  breaks.
- **`model/`** holds the shared types: a session's setup (`SessionConfig`), its result
  (`SessionResult`), a saved session (`SessionRecord`), categories and orientation.
- **`stats/StatsCalculator`** turns the session history into everything the Stats screen
  shows: streaks, goals, charts and insights. **`stats/Milestones`** works out the milestones
  reached.

### `service/`: the running timer

**`FocusForegroundService`** owns the engine and the Pomodoro controller while a session
runs, so the timer keeps going with the screen off or the app closed. It:
- shows the notification and its buttons,
- switches Do Not Disturb on and off,
- plays the alerts,
- saves the finished session, checks goals and milestones, and runs the auto-backup,
- holds reminders that come due mid-session until the session ends.

The screens bind to it and read its state as `StateFlow`s.

### `data/`: storage and the phone's hardware

- **`local/`** is the Room database: sessions, categories, Countdown presets and each day's
  goal. Schema changes go through a numbered `Migration` in `AppDatabase`, so history
  survives upgrades.
- **`repository/SessionRepository`** is the one way into the database, and builds the
  snapshots that backups are made from.
- **`settings/`** holds every setting in one `AppSettings` class, stored with DataStore by
  `SettingsRepository`.
- **`sensor/OrientationSensorSource`** turns the accelerometer, and the proximity sensor
  where there is one, into face-up / face-down readings.
- **`dnd/`**, **`goals/`** and **`backup/`** handle Do Not Disturb, the saved daily goals,
  and backup, restore and export.

### `ui/`: the screens

Each tab has a screen and a view model:
- `home/` is the Timer tab.
- `stats/` is the Stats tab.
- `settings/` is the Settings tab.

Around them:
- `lockscreen/` shows the running timer over the lock screen.
- `onboarding/` is the introduction.
- `components/` holds pieces shared between screens: the timer ring, the guided tour's
  spotlight and the session setup forms.
- `theme/` builds the colour schemes.

`MainActivity` hosts the tabs and handles the intents that widgets, tiles and notifications
open the app with.

### Around the app

- **`widget/`** has the home-screen widgets, built with Glance, and their setup screens.
  `WidgetLaunch` describes every way a widget, tile or notification can open the app.
- **`tile/`** has the two Quick Settings tiles and the long-press sheet.
- **`reminders/`** schedules the reminders with `AlarmManager` and decides, when one goes
  off, whether it applies.
- **`automation/`** lets other apps start sessions and follow the timer; see
  [automation.md](automation.md).

## Tests

Unit tests are in `app/src/test/`. They cover the timer engine, the Pomodoro controller, the
stats and milestones, the reminder rules, and a few helpers behind the Stats screen and the
Pomodoro widget. They run on the plain JVM, with no device needed:

```sh
./gradlew :app:testDebugUnitTest
```
