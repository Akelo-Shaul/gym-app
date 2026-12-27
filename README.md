# gym-app

A gym app for Android, and later iPhone. So far it holds a small test app that shows ten exercises in 3D and measures
how smoothly they run on a phone.

## Try it

On a phone with Android 12 or newer, open
[gym-3d-test.apk](https://github.com/Akelo-Shaul/gym-app/releases/download/3d-test/gym-3d-test.apk), allow the
installation, and tap **Run speed test**.

## Where things are

| Folder | What it holds |
| --- | --- |
| `app` | the test app, in Kotlin with Jetpack Compose. `PlayerScreen.kt` is the 3D screen for the real app |
| `app/src/main/assets/data` | the ten exercises |
| `exercise-player` | the 3D player, copied from [talktofit-3d-exercises](https://github.com/cihataykas/talktofit-3d-exercises) |
| `tools` | `copy_exercises.py` picks exercises from that repository, `emulator_check.py` tries the app in an emulator |
| `signing` | a public key for test builds only. The real app needs its own, kept out of the repository |

Build it with `./gradlew :app:assembleRelease`. Every push is built and tried by GitHub Actions.

## Licenses

The player, exercises and body models are MIT, and so are the gym machines from
[gym3d](https://github.com/devteamdrew/gym3d). Both texts ship in the app under **Licenses**. The TalktoFit name and
logo are not licensed and not used.
