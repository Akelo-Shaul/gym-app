# exercise-player

The Android player of [talktofit-3d-exercises](https://github.com/cihataykas/talktofit-3d-exercises), version 2.0.2,
copied from `android/player`. MIT, see [LICENSE](LICENSE).

Two changes. The constructor of `ExerciseLibrary` that takes a function is public, so that the app can download files. And
`onRendered` in `ExercisePlayerView`, and `onReady` and `onRendered` in `ExercisePlayer`, so that the app
can measure how smoothly it draws. To take over a newer version, copy the sources again and make those changes.
