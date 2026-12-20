# Habitora

A native Android habit tracker built with Kotlin, Jetpack Compose and Material 3.

## Features

- **Flexible habits**: every day, specific weekdays, or "X times per week", plus countable daily goals (e.g. 8 glasses of water)
- **Streaks that are fair**: today never breaks a streak while it is still open, rest days are skipped, weekly habits count in weeks
- **Today screen**: 7-day date strip for backfilling, progress ring, one-tap check-off with haptics, hide-completed option
- **Habit detail**: current/best streak, 30-day rate, tappable month calendar, 17-week heatmap
- **Insights**: weekly bars, consistency heatmap, habit ranking
- **Reminders**: per-habit time, skipped when already done, "Mark done" action in the notification, re-armed after reboot
- **Material You**: dynamic colour on Android 12+, light/dark/system theme, edge-to-edge, adaptive + themed launcher icon
- **Home screen widget**: add the Habitora widget to record today's habits with one tap, without opening the app
- **Screen-time limit habits**: set a daily phone-use limit; days are judged automatically from Android Usage Access (on-device only)
- **Private**: everything is stored locally in Room; nothing leaves the device

## Open and run

1. Open the `Habitora` folder in Android Studio (Ladybug or newer). Accept the prompt to create/sync the Gradle wrapper.
2. Let Gradle sync, then press Run on a device or emulator (API 26+).

## Structure

```
app/src/main/java/com/habitora/app/
  data/      Room entities, DAOs, repository, DataStore settings
  domain/    Streak and completion-rate engine, UI models, palette
  notify/    Alarm scheduler, reminder + boot receivers
  ui/        Theme, ViewModel, reusable components, screens
```

## Notes

- Reminders use inexact alarms (`setAndAllowWhileIdle`), so no exact-alarm permission is needed; delivery can drift by a few minutes under Doze.
- Notification permission is requested when a reminder is first switched on (Android 13+).

## Build on GitHub

Push the project to a GitHub repo. The workflow in `.github/workflows/build.yml` builds a debug APK on every push to `main`
(or run it manually from the Actions tab). Download `Habitora-debug-apk` from the run's Artifacts and install it on your phone.
