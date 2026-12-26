#!/usr/bin/env bash
# Only on an isolated GitHub runner, never on a developer's phone.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]
export ANDROID_SERIAL=emulator-5554
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
pkg=com.mochyy.mochymusic.ia2glass
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
stage=setup
trap 'echo "::error::Failed in $stage on line $LINENO"' ERR
image="system-images;android-$TEST_API;google_apis;x86_64"
sudo chmod a+rw /dev/kvm
sdkmanager "platform-tools" "emulator" "$image" >/dev/null
echo no | avdmanager create avd -n opus_ci --device pixel_5 -k "$image"
test -f "$ANDROID_AVD_HOME/opus_ci.ini" || { find "$HOME" -name opus_ci.ini 2>/dev/null | sed "s|^|::notice::|"; exit 1; }
stage=boot
adb start-server
emulator -avd opus_ci -port 5554 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader -memory 2048 -cores 2 -camera-back none -camera-front none > "$RUNNER_TEMP/emulator.log" 2>&1 &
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
adb shell input keyevent 82
adb install -g export/OPUS-Experimental.apk
adb shell run-as "$pkg" mkdir -p no_backup files/datastore
adb shell run-as "$pkg" touch no_backup/setup_wizard_completed
source tools/ia2-modern-fixture.sh
failures=0
for scenario in Frost Soft Deep Soft-edge Deep-edge Deep-recovery; do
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
                        pref("liquidTopFade",bytes([8,int(sys.argv[2].endswith("-edge"))])))
PY
  adb shell -T run-as "$pkg" tee files/datastore/settings.preferences_pb < "$RUNNER_TEMP/test.pb" >/dev/null
  adb shell -T run-as "$pkg" cat files/datastore/settings.preferences_pb | cmp - "$RUNNER_TEMP/test.pb"
  if [[ $scenario == Soft-edge ]]; then
    # Cover the mini player and the top fade together on a compact viewport.
    source tools/ia2-queue-fixture.sh
    adb shell wm size 1080x1340
  fi
  if [[ $scenario == *-recovery ]]; then
    adb shell run-as "$pkg" touch "no_backup/starting-glass-$effective"
  fi
  for attempt in 1 2; do
    adb logcat -c
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/com.mochyy.mochymusic.MainActivity" || true
    sleep 12
    adb shell input swipe 520 950 520 190 460
    sleep 2
    adb logcat -d -s OpusGlass:I > "$RUNNER_TEMP/glass.log"
    expected="Active $effective"
    if [[ $scenario == *-recovery && $attempt == 1 ]]; then expected=Recovery; fi
    adb shell dumpsys activity activities > "$RUNNER_TEMP/activity"
    check_material() {
      if [[ $scenario == *-edge || $scenario == *-recovery ]]; then
        adb shell dumpsys media_session > "$RUNNER_TEMP/session"
        grep -q IA2Fixture "$RUNNER_TEMP/session" || { echo "::error::Queue unconfirmed $scenario"; return 1; }
      fi
      if [[ $mode == Frost || $expected == Recovery ]]; then
        if [[ $expected == Recovery ]]; then grep -Fq Recovery "$RUNNER_TEMP/glass.log" || return 1; fi
        ! grep -Eq 'Backdrop drawn|Edge drawn' "$RUNNER_TEMP/glass.log"
      else
        grep -Fq "$expected" "$RUNNER_TEMP/glass.log" || return 1
        grep -Fq "Backdrop drawn" "$RUNNER_TEMP/glass.log" || return 1
        if [[ $scenario == *-edge ]]; then
          grep -Fq "Edge drawn" "$RUNNER_TEMP/glass.log"
        else
          ! grep -Fq "Edge drawn" "$RUNNER_TEMP/glass.log"
        fi
      fi
    }
    if ! check_material ||
        ! adb shell pidof -s "$pkg" || ! grep -Ei '(topResumedActivity|mResumedActivity).*'"$pkg" "$RUNNER_TEMP/activity" ||
        adb logcat -d -b crash | grep -qF "$pkg"; then
      echo "::error::$scenario failed on launch $attempt"
      grep -F OpusGlass "$RUNNER_TEMP/glass.log" | head -5 | sed 's/^/::notice::/' || true
      adb shell run-as "$pkg" cat files/last_crash.txt | grep -E 'Exception|Error|Caused by|at (com.mochyy|androidx.compose|android.graphics)' | head -16 | cut -c1-230 | sed 's/^/::error::/' || true
      adb logcat -d -b crash | grep -E 'Exception|Caused by|FATAL|Fatal signal|at (com.mochyy|androidx.compose|android.graphics)' | head -22 | cut -c1-260 | sed 's/^/::error::/' || true
      failures=$((failures+1))
      break
    fi
    echo "::notice::$scenario launch $attempt resumed"
    adb shell am force-stop "$pkg"
  done
done
exit "$failures"
