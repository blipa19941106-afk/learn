#!/usr/bin/env bash
# Installs the APK on the CI emulator, opens each main screen through the "route" extra and saves screenshots.
set -u
mkdir -p shots
adb install -r priors.apk
adb shell pm grant app.priors android.permission.POST_NOTIFICATIONS || true
adb logcat -c
SIZE=$(adb shell wm size | tail -1 | sed 's/.*: //' | tr -d '\r'); W=${SIZE%x*}; H=${SIZE#*x}
open() { adb shell am start -S -W -n app.priors/.MainActivity --es route "$1" ${2:-} > /dev/null < /dev/null; sleep "${3:-5}"; }
snap() { adb exec-out screencap -p > "shots/$1.png"; }
down() { adb shell input swipe $(( W / 2 )) $(( H * 75 / 100 )) $(( W / 2 )) $(( H * 25 / 100 )) 400; sleep 2; }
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
