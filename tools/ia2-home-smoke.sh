#!/usr/bin/env bash
# This test seeds setup markers and a typography choice in a disposable hosted emulator.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]
[[ $(adb get-serialno) == emulator-* ]]
pkg=com.mochyy.mochymusic.ia2home6
adb install -g "$(find export -type f -print -quit)"
adb shell run-as "$pkg" mkdir -p no_backup files/datastore shared_prefs
adb shell run-as "$pkg" touch no_backup/setup_wizard_completed
printf '%s\n' '<map><boolean name="vintage" value="false" /></map>' | adb shell -T run-as "$pkg" tee shared_prefs/opus_interface_mode.xml >/dev/null
seed_home() {
python3 - "$1" <<'PY' | adb shell -T run-as "$pkg" tee files/datastore/settings.preferences_pb >/dev/null
import sys
def field(n, data):
    return bytes([8*n+2,len(data)])+data
for key in ['setupCompleted', 'setupLanguageConfirmed']:
    sys.stdout.buffer.write(field(1, field(1, key.encode()) + field(2, b"\x08\x01")))
if sys.argv[1] == "classic":
    sys.stdout.buffer.write(field(1, field(1, b"liquidTopFade") + field(2, b"\x08\x01")))
    config = b'{"global":{"fontId":"builtin:sf_pro_display_classic"}}'
    sys.stdout.buffer.write(field(1, field(1, b"fontCustomizerConfig") + field(2, field(5, config))))
PY
}
seed_home default
adb shell wm size 720x1560
adb shell wm density 320
adb shell setprop debug.hwui.renderer skiagl
adb shell input keyevent 82
adb logcat -c
home_failures=0
for attempt in 1 2; do
  if [[ "$attempt" == 2 ]]; then
    # Only inject the classic setting into the disposable, stopped emulator app.
    seed_home classic
  fi
  adb shell am start -W -n "$pkg/com.mochyy.mochymusic.MainActivity"
  pid=$(adb shell pidof -s "$pkg")
  sleep 15
  for pass in 1 2 3; do
    timeout 15 adb exec-out uiautomator dump /dev/tty > "$RUNNER_TEMP/home.xml" || true
    if grep -qi 'Top Picks for You\|Lo mejor para ti' "$RUNNER_TEMP/home.xml"; then
      break
    fi
    sleep 4
  done
  if ! grep -qi 'Top Picks for You\|Lo mejor para ti' "$RUNNER_TEMP/home.xml"; then
    echo "::warning::Station heading not found on launch $attempt"
    adb logcat -d -b crash | grep -E 'Exception|Error|Fatal signal|at com.mochyy' | head -12 | cut -c1-190 | sed 's/^/::error::/' || true
    grep -oE 'text="[^"]+"' "$RUNNER_TEMP/home.xml" | head -10 | cut -c1-75 | sed 's/^/::notice::Emulator label /' || true
    home_failures=1
  fi
  if grep -qiE 'text="(Liked|Canciones que me gustan)("|&#10;)' "$RUNNER_TEMP/home.xml"; then
    echo "::error::Unexpected empty favorites banner on launch $attempt"
    home_failures=1
  fi
  if grep -qi "Top Picks for You\|Lo mejor para ti" "$RUNNER_TEMP/home.xml" && grep -qi "Mood for You\|Para tu estado de ánimo" "$RUNNER_TEMP/home.xml"; then
    echo "::notice::Station visible on fresh Home without history, launch $attempt"
  fi
  if grep -qi 'Listen Now\|Escuchar ahora' "$RUNNER_TEMP/home.xml"; then exit 1; fi
  if [[ "$attempt" == 2 ]]; then
    adb logcat -d -s OpusGlass:I "*:S" > "$RUNNER_TEMP/edge"
    grep -F "Edge drawn" "$RUNNER_TEMP/edge" || { echo "::error::Missing progressive blur on Home"; exit 1; }
    echo "::notice::Progressive blur active on Home with Liquid Glass off"
  fi
  adb shell input swipe 360 1190 360 300 540
  sleep 4
  adb shell input swipe 620 680 120 680 540
  sleep 3
  if [[ -z "$pid" || "$pid" != "$(adb shell pidof -s "$pkg" || true)" ]]; then
    echo "::error::Process lost on launch $attempt"
    adb logcat -d -b crash | grep -E 'Exception|Error|Fatal signal' | head -8 | cut -c1-190 | sed 's/^/::error::/' || true
    exit 1
  fi
  adb shell dumpsys activity activities > "$RUNNER_TEMP/activity"
  grep -E '(mResumedActivity|topResumedActivity).*ia2home6.*MainActivity' "$RUNNER_TEMP/activity"
  echo "::notice::Launch $attempt and two gestures, same foreground process on Android 14"
  adb shell am force-stop "$pkg"
done
adb install -t "$(find probe -name '*.apk' -print -quit)"
adb shell settings put global animator_duration_scale 1
adb shell am instrument -w -e class com.mochyy.mochymusic.VerseDeviceTest \
  "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/verse-results"
adb logcat -d -s OpusBlurTest:I "*:S" | sed "s/^/::notice::/"
if ! grep -q 'OK (9 tests)' "$RUNNER_TEMP/verse-results"; then
  grep -E 'Tests run:|Exception|Error|VerseDeviceTest|Caused by|INSTRUMENTATION' "$RUNNER_TEMP/verse-results" | head -25 | cut -c1-220 | sed 's/^/::error::/' || true
  exit 1
fi
[[ "$home_failures" == 0 ]] || exit 1
echo "::notice::Verse picker and drawer, artist cards and header, alternating title and credits, first and last like, frost tint in both themes, mood art, SF Pro fonts and switching, PNG story/card, MP4 with local silent WAV passed on Android 14"
