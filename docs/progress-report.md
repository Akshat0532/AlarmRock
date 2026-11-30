# AlarmRock Progress Report

**Last reviewed:** 2026-12-01

## Current state

AlarmRock is a Kotlin/Jetpack Compose alarm-app prototype with Room persistence, exact-alarm scheduling, alarm audio playback, and a math challenge flow. The debug APK builds and was launched on an Android 14 emulator. The current unit-test suite passes.

The app is not ready for Play Store release. The current Gradle configuration targets API 34, release signing has not been established or validated, and several screens still contain placeholder behavior.

## Completed in this development session

- Added a user-facing exact-alarm access settings action when scheduling fails for lack of access.
- Rechecks exact-alarm access on return from system settings and retries alarms that were pending because access was denied.
- Added a ViewModel test covering permission denial and retry after access is granted.
- Replaced the alarm receiver's direct background activity launch with an alarm-category foreground-service notification carrying a full-screen and tap intent.
- Added a Home screen notification-permission prompt for Android 13+ and a route to notification settings after denial.
- Added system time and time-zone change broadcasts to alarm restoration so enabled alarms are recalculated using the device's current local time.
- Added a time-zone calculation test for the same instant in UTC and Los Angeles.
- Validation: `./gradlew :app:testDebugUnitTest :app:assembleDebug` passed (15 unit tests).

## Known gaps

- `ChallengeKind` exposes math, exercise, QR, and memory, but the active alarm flow currently generates math questions only.
- Settings and statistics screens show static values; snooze, sound, and vibration settings are not fully connected to alarm behavior.
- Exact-alarm, notification, and time-zone recovery flows compile, but still need on-device validation on Android 12+.
- Full-screen intent eligibility, lock-screen presentation, reboot/time-change recovery, and OEM battery restrictions need device-level validation.
- The project targets API 34 and does not yet have a Play-ready signed release bundle.
- The current Android Gradle Plugin emits an SDK XML compatibility warning with the installed SDK tools.
- The repository tracks generated files under `app/build/`; those artifacts should be removed from version control.

## Release status

| Area | Status |
| --- | --- |
| Debug build and unit tests | Working |
| Alarm configuration and persistence | Implemented, migration strategy needs work |
| Exact-alarm permission recovery | Initial flow implemented; device testing pending |
| Challenge feature completeness | Incomplete |
| Alarm reliability across devices | Not yet certified |
| Play target SDK and release bundle | Not ready |
| Store listing, privacy, and policy declarations | Not ready |
