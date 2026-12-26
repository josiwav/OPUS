#!/usr/bin/env bash
# Only on an isolated GitHub runner, never on a developer's phone.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]
export ANDROID_SERIAL=emulator-5554
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
pkg=com.mochyy.mochymusic.ia2experimental
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
stage=setup
trap 'echo "::error::Failed in $stage on line $LINENO"' ERR
image='system-images;android-35;google_apis;x86_64'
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
failures=0
for mode in Frost Soft Deep; do
  stage=$mode
  adb shell am force-stop "$pkg"
  # AndroidX Preferences protobuf. Short, synthetic fields only, in a disposable AVD.
  python3 - "$mode" > "$RUNNER_TEMP/test.pb" <<'PY'
import sys
def field(n, data):
    assert len(data) < 128
    return bytes([8*n+2,len(data)])+data
def pref(k, v):
    return field(1,field(1,k.encode())+field(2,v))
sys.stdout.buffer.write(pref("setupCompleted", b"\x08\x01") +
                        pref("setupLanguageConfirmed", b"\x08\x01") +
                        pref("miniPlayerLens",field(5,sys.argv[1].encode())))
PY
  adb exec-in run-as "$pkg" tee files/datastore/settings.preferences_pb < "$RUNNER_TEMP/test.pb" >/dev/null
  for attempt in 1 2; do
    adb logcat -c
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/com.mochyy.mochymusic.MainActivity" || true
    sleep 10
    adb shell dumpsys activity activities > "$RUNNER_TEMP/activity"
    if ! adb shell pidof -s "$pkg" || ! grep -Ei '(topResumedActivity|mResumedActivity).*'"$pkg" "$RUNNER_TEMP/activity" ||
        adb logcat -d -b crash | grep -qF "$pkg"; then
      echo "::error::$mode failed on launch $attempt"
      adb shell run-as "$pkg" cat files/last_crash.txt | grep -E 'Exception|Error|Caused by|at (com.mochyy|androidx.compose|android.graphics)' | head -16 | cut -c1-230 | sed 's/^/::error::/' || true
      adb logcat -d -b crash | grep -E 'Exception|Caused by|FATAL|Fatal signal|at (com.mochyy|androidx.compose|android.graphics)' | head -22 | cut -c1-260 | sed 's/^/::error::/' || true
      failures=$((failures+1))
      break
    fi
    echo "::notice::$mode launch $attempt resumed"
    adb shell am force-stop "$pkg"
  done
done
exit "$failures"
