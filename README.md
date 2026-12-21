# Noir — Minimalist Pomodoro Timer

A native Android (Kotlin + Jetpack Compose) Pomodoro timer designed with a **pure black (`#000000`) AMOLED** aesthetic and **layered frosted glass** UI.

## Features

- **Pure Black + Frosted Glass UI**: True `#000000` background with translucent glass cards, specular hairline borders, subtle drifting ambient backdrop glow, and crisp tabular countdown digits.
- **Automatic 20 / 10 Cycle**: Pressing **Start** automatically runs a continuous **20-minute focus** block followed immediately by a **10-minute break**, repeating seamlessly.
- **Essential Controls**: **Start / Pause**, **Reset**, and quick phase **Skip** buttons, plus toggles for **Keep Screen On** and **Chime Alerts**.
- **Resilient Timing**: Tracks wall-clock timestamps across app backgrounding and screen-off states with zero drift.
- **Persistent Study Dashboard**: Local SQLite database (`study_sessions`) tracks every completed 20-minute cycle (and partial work sessions ≥ 1 minute) across restarts and displays:
  - Total study hours by **Day**, **Week**, and **Month**
  - Completed cycle counts and live active session indicator
  - Minimalist hourly (Day), Monday–Sunday (Week), and daily timeline (Month) bar charts
  - Recent sessions list with clear-history confirmation

## Tech Stack

- Kotlin 2.0.20 + Jetpack Compose (Material 3)
- AGP 8.5.2 / Gradle 8.8 / JVM 17
- Native Android `SQLiteOpenHelper` + `SharedPreferences` (zero heavy ORM or network dependencies)
- `minSdk 26` (Android 8.0+) / `targetSdk 35` / `compileSdk 35`

## Build Locally

```bash
chmod +x gradlew
./gradlew testDebugUnitTest assembleDebug
```

The compiled debug APK is written to:
`app/build/outputs/apk/debug/app-debug.apk`

## CI / Automated APK Builds

Every push triggers [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), which runs unit tests, executes `./gradlew assembleDebug`, and uploads `noir-pomodoro-debug-apk` as a workflow artifact.
