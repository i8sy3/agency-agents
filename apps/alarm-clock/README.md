# Alarm Clock (Android)

A small, dependency-free Android alarm clock. Prebuilt APK: [`AlarmClock.apk`](AlarmClock.apk).

## Features
- Add, edit and delete alarms (tap to edit, long-press to delete)
- One-shot or repeating alarms (any combination of weekdays)
- Optional label per alarm, on/off switch per alarm
- Full-screen ringing screen that shows over the lock screen and wakes the display
- Plays the system's default alarm sound on the alarm stream, plus vibration
- Snooze (10 min, or press a volume key) and Dismiss; auto-snoozes after 10 min of ringing
- Exact timing via `AlarmManager.setAlarmClock` (fires in Doze, shows in the status bar)
- Alarms are restored after reboot, time change or time-zone change

## Install
1. Copy `AlarmClock.apk` to your phone (or `adb install AlarmClock.apk`).
2. Open it and allow "Install unknown apps" for your file manager/browser when asked.
3. Android 6.0 (API 23) or newer. Newer Android versions may warn that the app was
   built for an older version of Android; tap **Install anyway**. On some phones
   (Xiaomi, Huawei, Samsung) disable battery optimisation for the app so alarms are not killed.

## Build from source
No Gradle or Android Studio needed, only Ubuntu packages:
```
sudo apt-get install openjdk-17-jdk android-sdk-platform-23 aapt dalvik-exchange zipalign apksigner
./build.sh
```
`build.sh` creates `debug.keystore` on first run and signs with it. Keep that file
if you want future builds to install as updates over the existing app.
