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
| `supabase` | the backup on the server: its table, its rules and the email with the sign-in code |
| `tools` | `build_catalog.py` writes the list of exercises, `copy_exercises.py` copies the 3D files of the free plans, `emulator_check.py` does a first workout in an emulator |
| `signing` | a public key for test builds only |

`./gradlew :shared:jvmTest` checks the rules and walks through the app without a phone. It leaves pictures of the screens in
`shared/build/screens`. `./gradlew :app:assembleRelease` builds the app.

`BackupTest` needs a Supabase on the same computer, and is skipped without one. Start it with `npx supabase start`, then set
`SUPABASE_URL`, `SUPABASE_KEY` and `MAILPIT_URL` from `npx supabase status`.

## Before the launch

- **Review:** no trainer has checked the plans in `Plans.kt`, the cues in `Cues.kt` or the 3D movements yet.
- **Subscription:** needs the public key of the app from RevenueCat in `gradle.properties`, an entitlement called `premium`, and an offering
  with a yearly and a monthly package. Until then Premium is a switch for testing. In Google Play, the grace period has to be 0 days.
- **Crash reports and counts:** need `google-services.json` from Firebase in the folder `app`. They stay off until the user agrees.
- **Email codes:** Supabase only sends them to everyone, and with our text, once an email service is set under Authentication, Emails,
  SMTP Settings. Then `supabase/templates/code.html` belongs in the templates "Confirm sign up" and "Magic link or OTP".
- **Google sign-in:** the final app id and signing key need their own "Android" client in Google Cloud, and Google has to publish the
  consent screen, or only test users can sign in.
- **Privacy:** a privacy policy has to say what the backup, the reports and the subscription service hold, and how to delete it.
- **3D files:** exercises that are not built in come from the library's GitHub page. The workflow "Upload the 3D exercises" copies them to
  Cloudflare R2, with the secrets `R2_ACCOUNT_ID`, `R2_BUCKET`, `R2_ACCESS_KEY_ID` and `R2_SECRET_ACCESS_KEY`. Then `ExerciseFiles.kt` needs
  the new address. The public r2.dev address is limited, so the launch needs an own domain.
- **Identity:** the name, the app id `app.gym.preview` and the signing key are placeholders.

## Licenses

The player, exercises and body models are MIT, and so are the gym machines from
[gym3d](https://github.com/devteamdrew/gym3d). The Barlow typeface has the SIL Open Font License. All texts ship in the app
under Settings, Licenses. The TalktoFit name and logo are not licensed and not used.
