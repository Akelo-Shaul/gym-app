# Gym App

An Android app that shows the right form of an exercise in 3D and keeps track of workouts. An iPhone app comes later, so
everything but the 3D player and the start of the app is shared Kotlin code.

## Try it

On a phone with Android 12 or newer, open
[gym-app.apk](https://github.com/Akelo-Shaul/gym-app/releases/download/app-preview/gym-app.apk) and allow the
installation. Every push replaces it with a new build.

## Where things are

| Folder | What it holds |
| --- | --- |
| `shared` | the app: `model` has the rules, `data` the plans, cues and database, `ui` the screens |
| `app` | what only Android has: the start, the 3D view, the downloads and the built-in 3D files |
| `exercise-player` | the 3D player, copied from [talktofit-3d-exercises](https://github.com/cihataykas/talktofit-3d-exercises) |
| `tools` | `build_catalog.py` writes the list of exercises, `copy_exercises.py` copies the 3D files of the free plans, `emulator_check.py` does a first workout in an emulator |
| `signing` | a public key for test builds only |

`./gradlew :shared:jvmTest` checks the rules and walks through the app without a phone. It leaves pictures of the screens in
`shared/build/screens`. `./gradlew :app:assembleRelease` builds the app.

## Before the launch

- **Review:** no trainer has checked the plans in `Plans.kt`, the cues in `Cues.kt` or the 3D movements yet.
- **Subscription:** `AppModel.premium` is a switch for testing. The subscription service has to replace it, and the prices in
  `OtherScreens.kt` have to come from Google Play.
- **Accounts:** everything is only on the phone. Rows have random ids and a time of change, so that they can be synced later.
- **3D files:** exercises that are not built in come from the library's GitHub page. `ExerciseFiles.kt` has the address to change.
- **Identity:** the name, the app id `app.gym.preview` and the signing key are placeholders.

## Licenses

The player, exercises and body models are MIT, and so are the gym machines from
[gym3d](https://github.com/devteamdrew/gym3d). The Barlow typeface has the SIL Open Font License. All texts ship in the app
under Settings, Licenses. The TalktoFit name and logo are not licensed and not used.
