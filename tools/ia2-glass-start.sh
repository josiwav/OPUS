#!/usr/bin/env bash
# Only on an isolated GitHub runner, never on a developer's phone.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]
export ANDROID_SERIAL=emulator-5554
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
pkg=com.mochyy.mochymusic.ia2switches
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
# Never let an unresponsive emulator hide which command stopped working.
adb() {
  local result=0
  timeout 60 "$ANDROID_HOME/platform-tools/adb" "$@" || result=$?
  if [[ $result == 124 ]]; then
    echo "::error::ADB timed out in $stage ($1 ${2:-})" >&2
    if ! kill -0 "$pid" 2>/dev/null; then echo "::error::Emulator process stopped" >&2; fi
  fi
  return "$result"
}
stage=setup
trap 'echo "::error::Failed in $stage on line $LINENO"' ERR
image="system-images;android-$TEST_API;google_apis;x86_64"
sudo chmod a+rw /dev/kvm
sdkmanager "platform-tools" "emulator" "$image" >/dev/null
echo no | avdmanager create avd -n opus_ci --device pixel_5 -k "$image"
test -f "$ANDROID_AVD_HOME/opus_ci.ini" || { find "$HOME" -name opus_ci.ini 2>/dev/null | sed "s|^|::notice::|"; exit 1; }
stage=boot
adb start-server
# SwiftShader can terminate the host emulator with the progressive edge
# and a restored queue on Android 13+. Keep the Android 12 control.
# SwANGLE uses a software GLES path. This is only an AVD setting.
renderer=swiftshader
if (( TEST_API >= 33 )); then renderer=swangle; fi
emulator -avd opus_ci -port 5554 -no-window -no-audio -no-boot-anim -no-snapshot -gpu "$renderer" -memory 2048 -cores 2 -camera-back none -camera-front none > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'timeout 5 adb emu kill || true' EXIT
for tick in {1..100}; do
  if ! kill -0 "$pid" || [[ $tick == 100 ]]; then
    tail -20 "$RUNNER_TEMP/emulator.log" | sed 's/^/::error::/'
    adb devices | sed 's/^/::notice::/'
    exit 1
  fi
  if adb shell getprop sys.boot_completed 2>/dev/null | grep -q 1; then break; fi
  sleep 2
done
echo "::notice::Emulator booted"
# Keep the same display metrics throughout each trial. SwiftShader runs on
# the host CPU, so render a compact 360 x 540dp phone instead of a full Pixel.
adb shell wm size 720x1080
adb shell wm density 320
if [[ $renderer == swangle ]]; then adb shell setprop debug.hwui.renderer skiagl; fi
adb shell input keyevent 82
adb install -g export/OPUS-Experimental.apk
adb shell run-as "$pkg" mkdir -p no_backup files/datastore
adb shell run-as "$pkg" touch no_backup/setup_wizard_completed
source tools/ia2-modern-fixture.sh
failures=0
for scenario in Frost Soft Deep Frost-edge Soft-edge Deep-edge Frost-edge-recovery Deep-recovery; do
  mode=${scenario%%-*}
  effective=$mode
  if [[ $mode == Deep && $TEST_API -lt 33 ]]; then effective=Soft; fi
  stage=$scenario
  adb shell am force-stop "$pkg"
  # AndroidX Preferences protobuf. Short, synthetic fields only, in a disposable AVD.
  python3 - "$mode" "$scenario" > "$RUNNER_TEMP/test.pb" <<'PY'
import sys
def field(n, data):
    assert len(data) < 128
    return bytes([8*n+2,len(data)])+data
def pref(k, v):
    return field(1,field(1,k.encode())+field(2,v))
sys.stdout.buffer.write(pref("setupCompleted", b"\x08\x01") +
                        pref("setupLanguageConfirmed", b"\x08\x01") +
                        pref("miniPlayerLens",field(5,sys.argv[1].encode())) +
                        pref("liquidTopFade",bytes([8,int("-edge" in sys.argv[2])])))
PY
  adb shell -T run-as "$pkg" tee files/datastore/settings.preferences_pb < "$RUNNER_TEMP/test.pb" >/dev/null
  adb shell -T run-as "$pkg" cat files/datastore/settings.preferences_pb | cmp - "$RUNNER_TEMP/test.pb"
  if [[ $scenario == *-edge* || $scenario == *-recovery ]]; then
    # Give each pair the same paused queue. The second launch restores the
    # first launch's saved data without rewriting any files between them.
    source tools/ia2-queue-fixture.sh
  fi
  if [[ $scenario == *-recovery ]]; then
    adb shell run-as "$pkg" touch "no_backup/starting-glass-$effective"
  fi
  for attempt in 1 2; do
    adb logcat -c
    stage="$scenario attempt $attempt"
    expected="Active $effective"
    if [[ $scenario == *-recovery && $attempt == 1 ]]; then expected=Recovery; fi
    # Follow the original process. Never pass a crash followed by a restart.
    : > "$RUNNER_TEMP/glass.log"
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/com.mochyy.mochymusic.MainActivity"
    app_pid=$(adb shell pidof -s "$pkg" || true)
    same_process() { [[ -n "$app_pid" && "$app_pid" == "$(adb shell pidof -s "$pkg" || true)" ]]; }
    if [[ $scenario == Frost ]]; then
      sleep 10
    else
      # Wait for the six post-activation frames instead of racing first-run
      # shader compilation or force-stopping the app with its marker armed.
      for tick in {1..40}; do
        adb logcat -d -s OpusGlass:I > "$RUNNER_TEMP/glass.log"
        if grep -Fq "$expected" "$RUNNER_TEMP/glass.log" || ! same_process; then break; fi
        sleep 1
      done
    fi
    scrolled=false
    if same_process && adb shell input swipe 360 690 360 120 550; then scrolled=true; fi
    sleep 4
    adb logcat -d -s OpusGlass:I >> "$RUNNER_TEMP/glass.log"
    adb shell dumpsys activity activities > "$RUNNER_TEMP/activity"
    check_material() {
      if [[ $scenario == *-edge || $scenario == *-recovery ]]; then
        # Recovery can be reported before the service has restored its MediaSession.
        for poll in {1..30}; do
          adb shell dumpsys media_session > "$RUNNER_TEMP/session"
          if grep -q IA2Fixture "$RUNNER_TEMP/session" || ! same_process; then break; fi
          sleep 1
        done
        grep -q IA2Fixture "$RUNNER_TEMP/session" || { echo "::error::Queue unconfirmed $scenario"; return 1; }
      fi
      local material=$effective
      if [[ $expected == Recovery ]]; then material=Frost; fi
      grep -Fq "Chrome drawn NavBar $material" "$RUNNER_TEMP/glass.log" || {
        echo "::error::Missing navigation draw for $material"; return 1;
      }
      if [[ $scenario == *-edge || $scenario == *-recovery ]]; then
        # A restored session may become visible several frames after activation.
        for poll in {1..10}; do
          if grep -Fq "Chrome drawn MiniPlayer $material" "$RUNNER_TEMP/glass.log" || ! same_process; then break; fi
          sleep 1
          adb logcat -d -s OpusGlass:I > "$RUNNER_TEMP/glass.log"
        done
        grep -Fq "Chrome drawn MiniPlayer $material" "$RUNNER_TEMP/glass.log" || {
          echo "::error::Missing mini player draw for $material"; return 1;
        }
      fi
      if [[ $expected == Recovery ]]; then
        grep -Fq Recovery "$RUNNER_TEMP/glass.log" || return 1
        ! grep -Eq 'Backdrop drawn|Edge drawn' "$RUNNER_TEMP/glass.log"
        return
      fi
      if [[ $scenario != Frost ]]; then
        grep -Fq "$expected" "$RUNNER_TEMP/glass.log" || return 1
      fi
      if [[ $mode == Frost ]]; then
        if grep -Fq "Backdrop drawn" "$RUNNER_TEMP/glass.log"; then return 1; fi
      else
        grep -Fq "Backdrop drawn" "$RUNNER_TEMP/glass.log" || return 1
      fi
      if [[ $scenario == *-edge* ]]; then
        # Home must draw more than the legacy 52 + 16 dp and status bar.
        awk -F'Edge drawn heightDp=' 'NF > 1 && $2+0 >= 100 { ok=1 } END { exit !ok }' "$RUNNER_TEMP/glass.log"
      else
        ! grep -Fq "Edge drawn" "$RUNNER_TEMP/glass.log"
      fi
    }
    if ! check_material ||
        ! same_process || [[ $scrolled != true ]] ||
        ! grep -Ei '(topResumedActivity|mResumedActivity).*'"$pkg" "$RUNNER_TEMP/activity" ||
        adb logcat -d -b events | grep -E "am_(anr|crash).*$pkg" ||
        adb logcat -d -b crash | grep -F "$pkg"; then
      echo "::error::$scenario failed on launch $attempt, swipe=$scrolled, PID=$app_pid, now=$(adb shell pidof -s "$pkg" || true)"
      adb logcat -d -b events | grep -E "am_(anr|crash).*$pkg" | cut -c1-140 | sed 's/^/::error::/' || true
      grep -F OpusGlass "$RUNNER_TEMP/glass.log" | head -15 | sed 's/^/::notice::/' || true
      adb shell run-as "$pkg" cat files/last_crash.txt | grep -E 'Exception|Error|Caused by|at (com.mochyy|androidx.compose|android.graphics)' | head -16 | cut -c1-230 | sed 's/^/::error::/' || true
      adb logcat -d -b crash | grep -E 'Exception|Caused by|FATAL|Fatal signal|at (com.mochyy|androidx.compose|android.graphics)' | head -22 | cut -c1-260 | sed 's/^/::error::/' || true
      failures=$((failures+1))
      break
    fi
    echo "::notice::$scenario launch $attempt resumed"
    adb shell am force-stop "$pkg"
  done
done
echo "::notice::API $TEST_API finished 8 scenarios, $failures failures"
if (( TEST_API == 34 )); then
  adb shell am force-stop "$pkg"
  stage="Live switches"
  adb install -t switches/controls.apk
  adb shell am instrument -w -e class com.mochyy.mochymusic.GlassControlsTest \
    "$pkg.test/androidx.test.runner.AndroidJUnitRunner" > "$RUNNER_TEMP/controls.log"
  if ! grep -Fq 'OK (1 test)' "$RUNNER_TEMP/controls.log"; then
    head -25 "$RUNNER_TEMP/controls.log" | cut -c1-220 | sed 's/^/::error::/'
    exit 1
  fi
  echo "::notice::Live switches passed"
fi
exit "$failures"
