# Stillday

![Stillday cover showing the Today agenda and monthly calendar](docs/images/cover.png)

Stillday turns a task list into an offline schedule for your Android phone. Add events by hand, or let the planner fit tasks around events you already have.

**[Download the Android APK](https://github.com/Yanu-desu/stillday/releases/latest/download/Stillday.apk)** · [Release notes and checksum](https://github.com/Yanu-desu/stillday/releases/latest) · [Design and interface](docs/design.md)

## App preview

| Today | Calendar | Schedule preview |
| --- | --- | --- |
| <img src="docs/images/today.png" alt="Daily agenda with time and category on each event card" width="225"> | <img src="docs/images/calendar.png" alt="Monthly calendar with a selected date and its events" width="225"> | <img src="docs/images/schedule-preview.png" alt="Generated task times shown before saving the schedule" width="225"> |
| Add, edit, and complete events in the day’s agenda. | Jump to a date to see its schedule. | Review the proposed times before adding new events. |

## Install

1. Open [Releases](https://github.com/Yanu-desu/stillday/releases/latest) and download `Stillday.apk` to an Android phone.
2. Open the APK from your Downloads folder and follow Android’s install prompt.
3. Launch **Stillday** from the home screen or app drawer.

Requires Android 8.0 or newer with an up-to-date Android System WebView. The app runs offline from its first launch.

## Your schedule stays on your device

The APK contains the entire planner, including its interface and scheduling logic. Android stores your events in the app’s private storage. Stillday requests no Android permissions, has no account or cloud sync, and excludes schedule storage from Android backup and device transfer. Clearing the app’s data or uninstalling it removes its schedules.

## Build from source

Open this repository in Android Studio with Android SDK Platform 35, Build Tools 35.0.0, and JDK 17 or newer. Sync the project and run the `app` configuration on a device or emulator. To build from the command line, run `./gradlew :app:assembleDebug` on macOS or Linux, or `gradlew.bat :app:assembleDebug` on Windows. The debug APK is written to `app/build/outputs/apk/debug/`.

Run `node checks/storage.cjs` to check how the planner reads and writes on-device schedules, including what happens when a write fails.

- [`planner/`](planner/) contains the interface, schedule generator, and icon source.
- [`app/`](app/) contains the Android entry point and local storage. The build bundles the planner into the APK.
- [`docs/design.md`](docs/design.md) documents the planning flow, screen states, and visual system.
