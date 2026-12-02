# R8 rules for FaceDown OSS.
#
# The app uses no reflection-based serialisation (backups use the platform's org.json), and
# Room, DataStore and Compose ship their own consumer rules.

# Every widget keeps its own class, under its own name. Glance finds a widget type's widgets
# by its class name, so when R8 merged the look-alike widget classes into one (Today and Streak
# into Grid, Timer into Pomodoro), updating one type redrew all of them with its content: the
# Streak and Grid widgets showed today's total, and the Pomodoro widget an unset Timer.
-keep class * extends androidx.glance.appwidget.GlanceAppWidget
