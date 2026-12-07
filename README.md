# Stillday

An offline personal planner for Android with a soft dark interface. Make a schedule from a task list, see how your day fits together, and keep your plans on your phone.

**[Download the Android APK](https://github.com/Yanu-desu/stillday/releases/latest/download/Stillday.apk)** · **[Design and interface](docs/design.md)**

<p>
  <img src="docs/images/today.png" alt="Stillday Today screen with the week and a color-coded agenda" width="225">
  <img src="docs/images/calendar.png" alt="Stillday monthly calendar and selected day’s schedule" width="225">
</p>

## What you can do

- Add events with a time, category, and notes. Edit them or mark them complete as the day goes on.
- Generate a schedule from a list of tasks. Set task durations, a planning window, and the time between tasks. Stillday fits them around your existing events and lets you preview the result before saving.
- Switch between the daily agenda, monthly calendar, and all plans.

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
- [`docs/design.md`](docs/design.md) documents the screens, colors, and app icon.
