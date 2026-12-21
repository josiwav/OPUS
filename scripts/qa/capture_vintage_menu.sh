#!/usr/bin/env bash
set -euo pipefail

export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
export ANDROID_SERIAL=emulator-5554
sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
image='system-images;android-34;google_apis;x86_64'
avd=OpusVintageReview
app=app.opus.music
app_data="/data/user/0/$app"
apk=signed/OPUS-1.4.0-universal-foss.apk
activity="$app/com.mochyy.mochymusic.IconDefault"
evidence=android-evidence
fixture="$RUNNER_TEMP/vintage-fixture"
mkdir -p "$evidence" "$ANDROID_AVD_HOME"

(cd signed && sha256sum --check --strict SHA256SUMS) | tee "$evidence/checksums.txt"
printf '%s  %s\n' f63bbddb15b1065757d1470122af40128a866ef7b0a8be3cccd253f4c755fb92 "$apk" | sha256sum --check --strict
jq -e '.commit == "e4a2e1a798ea2108b7ae97c99df7dffca5074639" and .version == "1.4.0" and .versionCode == 1018' signed/opus-update.json

[[ -c /dev/kvm ]]
sudo chmod a+rw /dev/kvm
set +o pipefail
yes | "$sdkmanager" --licenses > /dev/null
set -o pipefail
"$sdkmanager" --install emulator "$image"
"$ANDROID_HOME/emulator/emulator" -accel-check | tee "$evidence/acceleration.txt"
printf 'no\n' | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd -n "$avd" -k "$image"
"$ANDROID_HOME/emulator/emulator" -avd "$avd" -port 5554 -no-window -no-audio -no-snapshot -no-boot-anim \
    -no-metrics -accel on -gpu swangle -feature -Vulkan -cores 2 -memory 3072 > "$evidence/emulator.log" 2>&1 &
emulator_pid=$!

adb_qa() { timeout 24 adb "$@"; }
collect_evidence() {
    adb_qa logcat -d -v brief -s AndroidRuntime:E MochyCrash:E > "$evidence/crashes.txt" 2>&1 || true
    adb_qa shell dumpsys activity activities > "$evidence/activities.txt" 2>&1 || true
    timeout 8 adb emu kill || kill "$emulator_pid" || true
}
trap collect_evidence EXIT

timeout 180 adb wait-for-device
for ((attempt = 0; attempt < 42; attempt++)); do
    [[ "$(timeout 6 adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break
    sleep 4
done
[[ "$(adb_qa shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
[[ "$(adb_qa shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
adb_qa shell getprop ro.product.cpu.abilist > "$evidence/device-abis.txt"
adb_qa root
timeout 45 adb wait-for-device
[[ "$(adb_qa shell id -u | tr -d '\r')" == 0 ]]
adb_qa shell input keyevent KEYCODE_WAKEUP
adb_qa shell wm dismiss-keyguard
adb_qa shell wm size 720x1600
adb_qa shell wm density 320

timeout 110 adb install --no-streaming "$apk" | tee "$evidence/install.txt"
adb_qa shell dumpsys package "$app" | grep -E 'versionCode=1018|versionName=1.4.0|primaryCpuAbi=' > "$evidence/package.txt"
grep -Fq 'versionCode=1018' "$evidence/package.txt"
adb_qa shell pm grant "$app" android.permission.POST_NOTIFICATIONS
installed=$(adb_qa shell pm path "$app" | sed -n 's/^package://p' | tr -d '\r' | head -1)
[[ "$installed" == /data/app/*/base.apk ]]
adb_qa shell sha256sum "$installed" | tee "$evidence/installed-sha.txt" | grep -Fq f63bbddb15b1065757d1470122af40128a866ef7b0a8be3cccd253f4c755fb92

python3 scripts/qa/seed_vintage_capture.py "$fixture"
adb_qa push "$fixture" /data/local/tmp/opus-fixture >/dev/null
adb_qa shell "uid=\$(stat -c '%u' '$app_data'); test \"\$uid\" -ge 10000 && \
  mkdir -p '$app_data/files/datastore' '$app_data/no_backup' '$app_data/shared_prefs' && \
  cp /data/local/tmp/opus-fixture/settings.preferences_pb '$app_data/files/datastore/' && \
  cp /data/local/tmp/opus-fixture/setup_wizard_completed '$app_data/no_backup/' && \
  cp /data/local/tmp/opus-fixture/*.xml '$app_data/shared_prefs/' && \
  chown -R \"\$uid:\$uid\" '$app_data/files' '$app_data/no_backup' '$app_data/shared_prefs' && \
  restorecon -RF '$app_data/files' '$app_data/no_backup' '$app_data/shared_prefs'"
adb_qa shell am start -W -a android.intent.action.MAIN -n "$activity" | tee "$evidence/start-activity.txt"
sleep 7
adb_qa exec-out screencap -p > "$evidence/vintage-menu-first.png"
if adb_qa shell uiautomator dump /data/local/tmp/opus-window.xml; then
    adb_qa pull /data/local/tmp/opus-window.xml "$evidence/vintage-menu.xml" >/dev/null
    ! grep -Fq 'package="com.android.permissioncontroller"' "$evidence/vintage-menu.xml"
fi
sleep 3
adb_qa exec-out screencap -p > "$evidence/vintage-menu.png"
