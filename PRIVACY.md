# Privacy

FlipFocus collects nothing. It has no accounts, no ads, no analytics and no crash
reporting, and it doesn't have Android's internet permission, so it can't send anything
anywhere.

## What's stored on your phone

Everything below lives in the app's private storage and is deleted when the app is
uninstalled.

- **Your sessions:** when each one started and ended, how long you focused, how many times
  the phone was picked up, its category and notes, and which Pomodoro it was a round of.
- **Categories and presets** you've set up.
- **Each day's daily goal**, as it was on that day, so past days keep the goal they had.
- **Settings**, and each widget's setup.

## Where it can go, if you choose

- **Backups and exports.** Backup (JSON), export (CSV) and auto-backup write only to a file or
  folder you pick. If that folder is synced by another app, such as Nextcloud or Google
  Drive, that app uploads it, under its own privacy policy.
- **Your phone's own backup.** The app allows Android's device backup. If your phone backs up
  app data (for example to your Google account), the app's data can be part of it. That's
  set in your phone's settings, not in FlipFocus.
- **Automation.** When automation is on (Settings → Timer options → Automation), other apps
  on your phone can start a session and see what the timer is doing. See
  [docs/automation.md](docs/automation.md).

## Permissions

| Permission | Why |
|---|---|
| Notifications (`POST_NOTIFICATIONS`) | The running timer's notification, reminders, milestones and session results. |
| Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`) | Keeps the timer running while the screen is off or the app is closed. |
| Do Not Disturb access (`ACCESS_NOTIFICATION_POLICY`) | Turns Do Not Disturb on during a session when you ask for it, and back off afterwards. |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | The optional lock-screen view of the running timer. |
| Alarms & reminders (`SCHEDULE_EXACT_ALARM`) | Sends reminders at the time you set. Without it, Android may send them up to an hour late. |
| Run at startup (`RECEIVE_BOOT_COMPLETED`) | Sets reminders up again after the phone restarts. |
| Vibration (`VIBRATE`) | Buzzes when a session reaches its target or a break ends, after a pickup if you turn that on, and when automation sets up a session. |
| Keep awake (`WAKE_LOCK`) | Keeps the phone's processor running during a session or break, so the timer stays on time with the screen off. Also used by WorkManager, which updates the home-screen widgets. |
| Network state (`ACCESS_NETWORK_STATE`) | Added by WorkManager. It can't be used to go online. |

The optional ones (Do Not Disturb, Display over other apps, Alarms & reminders) are only
asked for when you turn on the feature that needs them.

Telling when the phone is face down uses the accelerometer and, if the phone has one, the
proximity sensor. Neither needs a permission.
Noticing a phone call, on Android 12 and later, uses the phone's audio mode (whether a call is
ringing or going on), which needs no permission either: the app never sees who is calling.

## Questions

Open an issue on the project's repository.
