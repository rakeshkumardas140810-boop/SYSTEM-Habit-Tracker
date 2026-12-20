# SYSTEM — Android Habit Tracker

A small offline-first Android app built with Kotlin and Jetpack Compose.

## Included
- Light and dark themes (toggle with the gear icon in the top bar)
- Add, complete, and delete habits
- Daily completion percentage and today's breakdown
- Daily mood, productivity score, and notes
- Local persistence using Android SharedPreferences; no account or network permission is used

## Build an APK
1. Install Android Studio (stable) and the Android SDK Platform 35.
2. Extract this project ZIP.
3. In Android Studio choose **Open** and select the `SYSTEM-Habit-Tracker` folder.
4. Allow Gradle sync to finish. Use JDK 17 if Android Studio asks.
5. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. Find the debug APK at `app/build/outputs/apk/debug/app-debug.apk`.
7. Transfer it to your Android phone and install it. Android may ask you to allow installs from that file manager.

## Notes
- The project is a starter implementation, not a Play Store release.
- Habit completion is currently a single current-day status; daily mood and notes are stored under a date key. A later iteration can add a full historical habit-completion log, reminders, export/backup, and charts.
- The app has no internet permission and stores data locally on the device.
