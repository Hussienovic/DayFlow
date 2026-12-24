# Dayflow — Android starter project

A native Android routine tracker built with Kotlin + Jetpack Compose. The UI is intentionally calm and Apple-inspired: soft neutral surfaces, rounded cards, restrained blue accent, and clear typography.

## Included
- English interface
- Local-only task status storage
- Complete / Skip / Pending states
- Sequential current-task notification with Complete and Skip actions
- Daily logical reset at 6:00 AM local device time
- Re-schedules reset after reboot / app update
- GitHub Actions workflow to build and upload a debug APK

## Build without a local computer
1. Create a new GitHub repository (for example `dayflow-android`).
2. Upload the contents of this project to the repository root.
3. Open the repository's **Actions** tab.
4. Select **Build Dayflow APK**, then choose **Run workflow** (or push to `main`).
5. Open the completed workflow run and download the `dayflow-debug-apk` artifact.
6. Extract it and install `app-debug.apk` on your Android phone. You may need to allow installation from your browser or file manager.

## Important Android notes
- Android 13+ asks for notification permission on first launch.
- The notification is marked ongoing and offers Complete / Skip actions. Android and some device manufacturers can still restrict notifications or background work; users should allow Dayflow notifications and avoid putting it into a restricted battery mode.
- The reset alarm uses an exact alarm when Android allows it, and falls back to an inexact idle-compatible alarm otherwise. For exact timing on Android 12+, the user may need to allow alarms and reminders for Dayflow in system settings.
- This is a starter build, not a Play Store release. It uses a debug APK; a production release should be signed with a private release key.
- The gym task is optional in the routine, but can currently be completed or skipped like the other tasks.
- Current task order follows the routine defined in the project. Edit `TaskData.kt` to change it.

## Project settings
- Application ID: `com.dayflow.app`
- Minimum Android: 8.0 (API 26)
- Target SDK: 35
