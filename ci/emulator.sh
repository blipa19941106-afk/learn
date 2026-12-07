#!/usr/bin/env bash
# Installs the APK on the CI emulator, opens each main screen through the "route" extra and saves screenshots.
set -u
mkdir -p shots
adb install -r priors.apk
adb shell pm grant app.priors android.permission.POST_NOTIFICATIONS || true
adb logcat -c
# The emulator's launcher often stalls at boot and its "isn't responding" dialog covers the app and swallows swipes.
adb shell settings put global hide_error_dialogs 1
adb shell cmd uimode night yes; sleep 1; adb shell cmd uimode night no; sleep 20
SIZE=$(adb shell wm size | tail -1 | sed 's/.*: //' | tr -d '\r'); W=${SIZE%x*}; H=${SIZE#*x}
open() { adb shell am start -S -W -n app.priors/.MainActivity --es route "$1" ${2:-} > /dev/null < /dev/null; sleep "${3:-5}"; }
# Taps "Wait" on any system "isn't responding" dialog that is still on screen.
clear_anr() {
  for _ in 1 2 3; do
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 < /dev/null || return 0
    b=$(adb shell cat /sdcard/ui.xml < /dev/null | grep -o 'text="Wait"[^>]*bounds="[^"]*"' | grep -o 'bounds="[^"]*"' | head -1)
    [ -z "$b" ] && return 0
    set -- $(echo "$b" | grep -o '[0-9]\+' | tr '\n' ' ')
    adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )) < /dev/null
    sleep 2
  done
}
snap() { clear_anr; adb exec-out screencap -p > "shots/$1.png"; }
down() { clear_anr; adb shell input swipe $(( W / 2 )) $(( H * 75 / 100 )) $(( W / 2 )) $(( H * 25 / 100 )) 400 < /dev/null; sleep 2; }
ROUTES_FILE=ci/routes.txt
n=0
while read -r name route extra <&3; do
  [ -z "$name" ] && continue
  case "$name" in \#*) continue;; esac
  if [ "$name" = "night" ]; then adb shell cmd uimode night yes; sleep 3; continue; fi
  n=$((n+1)); tag=$(printf "%02d" $n)
  if [ "$extra" = "seed" ]; then open "$route" "--ez ci_seed true" 9; else open "$route"; fi
  snap "$tag-$name"
  if [ "$extra" = "scroll" ]; then down; snap "$tag-$name-b"; down; snap "$tag-$name-c"; fi
done 3< "$ROUTES_FILE"
adb logcat -d | grep -E "AndroidRuntime|FATAL|app.priors|System.err" | tail -150 > shots/logcat.txt || true
echo "screen ${W}x${H}" >> shots/logcat.txt
ls -la shots
