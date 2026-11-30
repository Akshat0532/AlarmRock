# AlarmRock Development Roadmap

This roadmap prioritizes reliable alarm delivery and Play policy compliance before store submission. Complete each phase's acceptance criteria before moving to release.

## Phase 1 — Reliable alarm delivery

**In progress:** permission and notification paths are implemented; device-level reliability testing remains.

- [x] Add an exact-alarm access settings path and retry a pending alarm after access is granted.
- [x] Replace the receiver's direct background activity launch with an alarm-category notification carrying a full-screen and tap intent.
- [x] Add contextual notification-permission guidance and a notification-settings fallback.
- [x] Recalculate enabled alarms after system wall-clock or time-zone changes.
- Validate exact-alarm and notification access on Android 12+ when access is granted, denied, and revoked.
- Verify full-screen intent behavior on locked and unlocked screens; complete the corresponding Play Console declaration if the app qualifies as an alarm app.
- Confirm notification behavior when the runtime permission or notification channel is disabled.
- Re-evaluate the foreground-service type and document why the selected type matches alarm playback.
- Reschedule alarms after boot, app replacement, wall-clock changes, and time-zone changes.
- Exercise alarms through Doze, locked-screen, reboot, process death, and common OEM battery-management behavior.

**Done when:** alarms either fire at their configured local time or the app clearly explains which permission or system restriction prevents delivery; dismiss and snooze stop or reschedule audio consistently.

## Phase 2 — Complete advertised features

- Implement each selectable challenge type end-to-end, or remove unsupported choices until implemented.
- Add real snooze, alarm sound, and vibration behavior and connect each setting to playback.
- Persist wake-up outcomes and calculate statistics from recorded events rather than static display values.
- Make settings editable and persisted; use validated time/day selectors and bounded challenge inputs instead of free-form values.
- Add accessible labels and semantics for interactive icons, controls, and alarm actions.

**Done when:** every visible setting and challenge changes app behavior and survives app restarts.

## Phase 3 — Data safety and test coverage

- Replace Room's destructive migration fallback with exported schemas and tested migrations.
- Define an explicit backup/restore policy and ensure restored enabled alarms are rescheduled.
- Add tests for alarm receiver/service behavior, permission flows, Room migrations, UI navigation, and challenge completion.
- Test supported API levels and physical devices; record known limitations for OEM-specific restrictions.

**Done when:** upgrades preserve alarms and automated plus device tests cover the critical wake-up path.

## Phase 4 — Play-compatible build

- Upgrade `compileSdk` and `targetSdk` and the compatible Android Gradle Plugin, Gradle, Kotlin, and Compose toolchain. Google Play currently requires new apps and updates to target API 36 or higher; check the [current target API requirement](https://developer.android.com/google/play/requirements/target-sdk) again before submission.
- Review exact-alarm, full-screen-intent, notification, and foreground-service declarations against current Android and Play policies.
- Create a signed release Android App Bundle, configure Play App Signing, keep upload keys out of source control, and increment `versionCode` for releases.
- Enable and verify release shrinking/obfuscation and retain the mapping file for each release.

**Done when:** a release AAB installs from an internal testing track and passes Play Console pre-launch checks.

## Phase 5 — Store readiness and rollout

- Create original launcher/store artwork, screenshots, a feature graphic, and a clear listing that matches implemented functionality.
- Publish a privacy policy and accurately complete Data safety, content rating, app access, and permission declarations.
- Remove unused permissions and libraries, including camera/QR dependencies if QR scanning is not part of the shipped feature set.
- Roll out through internal and closed testing, resolve crashes and policy warnings, then use a staged production rollout.

**Done when:** the listing and declarations are complete, testers validate the release, and no known critical alarm-delivery or data-loss issues remain.
