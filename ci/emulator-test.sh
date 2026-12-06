#!/usr/bin/env bash
# Installs the APK on the CI emulator, walks through the main screens and saves screenshots.
set -u
mkdir -p shots
adb install -r evidence-ledger.apk
adb logcat -c
adb shell am start -W -n app.evidence.ledger/.MainActivity
sleep 10
SIZE=$(adb shell wm size | tail -1 | sed 's/.*: //' | tr -d '\r'); W=${SIZE%x*}; H=${SIZE#*x}
snap() { adb exec-out screencap -p > "shots/$1.png"; }
tap() { adb shell input tap $(( W * $1 / 100 )) $(( H * $2 / 100 )); sleep 3; }
snap 01-today-light
tap 30 92; snap 02-browse-light
tap 27 20; snap 03-area-light
tap 50 27; snap 04-entry-light
adb shell input swipe $(( W / 2 )) $(( H * 70 / 100 )) $(( W / 2 )) $(( H * 25 / 100 )) 300; sleep 2; snap 05-entry-scrolled-light
adb shell input keyevent 4; sleep 2; snap 06-after-back-light
adb shell svc wifi disable; adb shell svc data disable; sleep 2
adb shell am force-stop app.evidence.ledger
adb shell cmd uimode night yes; sleep 2
adb shell am start -W -n app.evidence.ledger/.MainActivity; sleep 8
snap 07-today-dark-offline
tap 50 92; snap 08-search-dark
tap 90 92; snap 09-library-dark
adb logcat -d | grep -iE "chromium|AndroidRuntime|evidence.ledger" | tail -80 > shots/logcat.txt || true
echo "screen ${W}x${H}" >> shots/logcat.txt
ls -la shots
