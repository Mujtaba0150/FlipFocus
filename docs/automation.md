# Automation

Other apps (Tasker, MacroDroid, Automate, KWGT, KLWP…) can start a FlipFocus session and
follow what the timer is doing.

## Starting a session

A request only *sets up* a session: the phone gives a short buzz and FlipFocus opens on it,
waiting for the phone to be flipped face down, just like pressing Start. If it isn't
flipped in time, nothing happens. A request that arrives while a session is already under
way is ignored.

This can be turned off in **Settings → Timer options → Automation**.

### As an intent

Start an **activity** (not a broadcast) with:

| | |
|---|---|
| Action | `dev.focusdown.app.action.START_SESSION` |
| Package | `dev.focusdown.app` (optional) |

Extras, all optional:

| Extra | Type | Meaning |
|---|---|---|
| `minutes` | int or string | Length of the session, 1–999 |
| `category` | string | Category name (any case) or id |
| `overtime` | boolean or string | Keep counting past the target |
| `dnd` | boolean or string | Do Not Disturb while focused (needs DND access) |
| `no_pause` | boolean or string | No pause mode |

Booleans can also be sent as text: `true`/`false`, `1`/`0`, `yes`/`no`, `on`/`off`.

Anything left out (or a category that doesn't exist) comes from the Quick Settings tile's
default session, set in **Settings → Quick Settings tile**.

### As a link

For apps that can only open links, such as KWGT's *Open link* action:

```
flipfocus://start?minutes=25&category=Study&overtime=true
```

The parameters are the same as the extras above.

### From adb (for testing)

```
adb shell am start -a dev.focusdown.app.action.START_SESSION --es minutes 25 --es category Study
```

## Following the timer

Each time the timer's state changes, FlipFocus sends it out. It doesn't send every tick:
use `ends_at` to count down.

| Value | Meaning |
|---|---|
| `state` | `ready` (waiting for the flip), `running`, `picked_up` (in the grace period), `paused`, `finished`, `failed` or `idle` |
| `minutes_left` | Minutes to the target, rounded up; 0 without one |
| `ends_at` | While `running`: when the target is reached, in milliseconds since 1970; otherwise 0 |
| `elapsed_seconds` | Focused time so far |
| `target_minutes` | The session's length; 0 for Freehand |
| `category` | The session's category |
| `today_minutes` | Today's saved focus. `finished` is sent once the session is saved, so it's included |

The onboarding test drive is never sent.

### Broadcast (Tasker, MacroDroid…)

Action `dev.focusdown.app.action.SESSION_STATE`, with each value above as a string extra.
`minutes_left_int` (int) and `ends_at_millis` (long) are also there as numbers.

In Tasker: *Profile → Event → System → Intent Received*, action
`dev.focusdown.app.action.SESSION_STATE`. The extras become local variables such as
`%state` and `%minutes_left`.

### KWGT / KLWP / KLCK

The same values are sent straight to Kustom, so no other app is needed:

```
$br(flipfocus, state)$
$br(flipfocus, minutes_left)$
$br(flipfocus, category)$
```

For a live countdown, compare `ends_at` (milliseconds since 1970) with the current time.

Kustom keeps the last value it received, so a widget added after a session started shows
nothing until the next change.
