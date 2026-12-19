# Field Visit Tracker

An Android app for recording field visits and reviewing the visits entered during the current local day. Visits are saved on-device with Room, then passed to a simulated synchronization service.

## Features

- View today's visits with shop name, outcome, optional notes, date and time, and sync status.
- Add a visit with a required shop name and one of three outcomes: Interested, Not Interested, or Follow-up.
- Retry synchronization for visits marked Failed.
- Store visits locally so they remain available regardless of synchronization outcome.

## Technologies

- Kotlin and Android Gradle Plugin 9.3.3
- Jetpack Compose, Material 3, and Activity Compose
- AndroidX Lifecycle ViewModel, Coroutines, Flow, and lifecycle-aware Compose collection
- Room 2.8.5 for local persistence, with KSP for Room code generation
- Gradle 9.5.0 wrapper and a version catalog in `gradle/libs.versions.toml`

The app uses a Compose UI and does not include Navigation Compose, Hilt, WorkManager, or a real backend client.

## Architecture

`MainActivity` creates the Room database, `VisitRepository`, and `FakeVisitApi`, then obtains `VisitViewModel` using a small `ViewModelProvider.Factory`. `VisitTrackerApp` switches between the visits list and add form. The UI observes `StateFlow` values from the ViewModel; the ViewModel launches repository operations in `viewModelScope`. The repository uses the DAO for persistence and synchronization status updates.

## Project structure

```text
FieldVisitTracker/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/rinu/fieldvisittracker/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── FakeVisitApi.kt
│       │   │   │   ├── Visit.kt
│       │   │   │   ├── VisitDao.kt
│       │   │   │   ├── VisitDatabase.kt
│       │   │   │   └── VisitRepository.kt
│       │   │   ├── ui/
│       │   │   │   ├── VisitScreens.kt
│       │   │   │   └── theme/
│       │   │   └── viewmodel/
│       │   │       └── VisitViewModel.kt
│       │   └── res/
│       ├── test/                 # Starter example test source
│       └── androidTest/          # Starter example instrumented test source
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

## Build and run

Prerequisites: Android Studio with Android SDK Platform 37 installed, or a configured Android SDK and Java environment for command-line Gradle builds. The project targets Android 7.0 (API 24) and later.

1. Open `D:\FieldVisitTracker` in Android Studio and allow Gradle sync to finish.
2. Connect an Android device with USB debugging enabled, or start an emulator running API 24 or later.
3. Select the `app` run configuration and click **Run**.

To build a debug APK from PowerShell in the project root:

```powershell
.\gradlew.bat :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To install to a connected device using Gradle, run:

```powershell
.\gradlew.bat :app:installDebug
```

## Offline-first synchronization flow

1. The repository inserts a new visit into Room with status `Pending` before attempting synchronization.
2. `FakeVisitApi` simulates a delayed request and can randomly fail. It does not connect to a real backend or send data over the network.
3. After the simulated request, the repository records `Synced` on success or `Failed` on failure. The local visit remains stored in either case.
4. The UI offers **Retry** only for a `Failed` visit. The repository retries only visits that are still marked `Failed`.

The fake API's accepted ID set exists only in memory. It is useful for exercising the local status flow, but it does not represent durable server state.

## Manual testing scenarios

No project-specific automated test suite has been implemented; the `test` and `androidTest` source sets contain starter example tests. These scenarios can be checked by running the app on an emulator or device:

- Open the app with an empty database and confirm the empty state and Add Visit action appear.
- Try to save with a blank or whitespace-only shop name; confirm the form displays validation and does not save.
- Save a visit with each available outcome, with and without notes; confirm it appears in today's list with a timestamp.
- Confirm visits display `Pending`, `Synced`, or `Failed` as synchronization resolves. Since the fake API fails randomly, repeat the scenario as needed to observe both outcomes.
- When a visit is `Failed`, confirm Retry appears, tap it, and confirm its status updates after another simulated attempt.
- Navigate back from the add form using the Back control and the device Back action.
- Restart the app and confirm locally saved visits remain available in Room.

## Future improvements

- Replace `FakeVisitApi` with a real backend client and define authentication and server error handling.
- Add durable background synchronization and a clear retry policy.
- Add automated repository, ViewModel, and Compose UI tests.
- Add richer visit fields, search, and date-range history as product needs become clear.
