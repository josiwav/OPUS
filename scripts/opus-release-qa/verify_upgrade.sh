#!/usr/bin/env bash
set -euo pipefail

variant=$1
from_code=$2
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
export ANDROID_SERIAL=emulator-5554
boot_image='system-images;android-34;google_apis;x86_64'
sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
app=app.opus.music
activity="$app/com.mochyy.mochymusic.IconDefault"
appdata="/data/user/0/$app"
evidence=android-evidence
fixture="$RUNNER_TEMP/upgrade-fixture"
review=scripts/opus-release-qa
candidate="candidate/OPUS-1.4.0-$variant-foss.apk"
base_apk=$(find baseline -maxdepth 1 -name "OPUS-*-$variant-foss.apk" -type f)
[[ -f "$base_apk" && -f "$candidate" ]]
abi=()
if [[ "$variant" == arm64 ]]; then abi=(--abi arm64-v8a); else abi=(--abi x86_64); fi
mkdir -p "$evidence" "$ANDROID_AVD_HOME"
(cd candidate && sha256sum --check --strict SHA256SUMS) | tee "$evidence/candidate-checksums.txt"
if [[ "$from_code" == 1018 ]]; then
    (cd baseline && sha256sum --check --strict SHA256SUMS) | tee "$evidence/baseline-checksums.txt"
else
    case "$variant" in
        arm64) baseline_hash=f923b9f04bbe484164d4d4745ec576c8234bea5d38a8d80aaccb4369aa0e0501 ;;
        universal) baseline_hash=76e5a97ec48f6092da02247789d808839af3aa4c1c8a4917393cac0338ae782e ;;
    esac
    printf '%s  %s\n' "$baseline_hash" "$base_apk" | sha256sum --check --strict
fi
jq -e '.commit == "f12bd8cd4978710ec95f79ec87ff9bd855d509df" and .versionCode == 1019 and .version == "1.4.0"' candidate/opus-update.json

[[ -c /dev/kvm ]]
sudo chmod a+rw /dev/kvm
set +o pipefail
yes | "$sdkmanager" --licenses > /dev/null
set -o pipefail
"$sdkmanager" --install emulator "$boot_image"
"$ANDROID_HOME/emulator/emulator" -accel-check | tee "$evidence/acceleration.txt"
printf 'no\n' | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd -n OpusReview -k "$boot_image"
"$ANDROID_HOME/emulator/emulator" -avd OpusReview -port 5554 -no-window -no-audio -no-snapshot -no-boot-anim \
    -no-metrics -accel on -gpu swangle -feature -Vulkan -cores 2 -memory 3072 > "$evidence/emulator.log" 2>&1 &
process=$!

bridge() { timeout 28 adb "$@"; }
collect() {
    bridge logcat -d -v threadtime -s AndroidRuntime:E MochyCrash:E > "$evidence/crashes.txt" 2>&1 || true
    bridge shell dumpsys media_session > "$evidence/media-session.txt" 2>&1 || true
    timeout 8 adb emu kill || kill "$process" || true
}
trap collect EXIT

timeout 180 adb wait-for-device
for ((attempt = 0; attempt < 42; attempt++)); do
    [[ "$(timeout 6 adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break
    sleep 4
done
[[ "$(bridge shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
[[ "$(bridge shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
bridge shell getprop ro.product.cpu.abilist | tee "$evidence/device-abis.txt" | grep -q "${abi[1]}"
bridge root
timeout 45 adb wait-for-device
[[ "$(bridge shell id -u | tr -d '\r')" == 0 ]]
bridge shell input keyevent KEYCODE_WAKEUP
bridge shell wm dismiss-keyguard
bridge shell wm size 720x1600
bridge shell wm density 320

install() {
    local apk=$1 code=$2
    timeout 110 adb install -r --no-streaming "${abi[@]}" "$apk" | tee "$evidence/install-$code.txt"
    bridge shell dumpsys package "$app" | grep -E 'versionCode=|versionName=|primaryCpuAbi=' | tee "$evidence/package-$code.txt"
    grep -Fq "versionCode=$code " "$evidence/package-$code.txt"
    grep -Fq "primaryCpuAbi=${abi[1]}" "$evidence/package-$code.txt"
    local file sha android_sha
    file=$(bridge shell pm path "$app" | sed -n 's/^package://p' | tr -d '\r' | head -1)
    [[ "$file" == /data/app/*/base.apk ]]
    sha=$(sha256sum "$apk" | cut -d ' ' -f1)
    android_sha=$(bridge shell sha256sum "$file" | cut -d ' ' -f1)
    [[ "$sha" == "$android_sha" ]]
    printf '%s  %s\n' "$sha" "$(basename "$apk")" | tee "$evidence/installed-$code.txt"
}

snapshot() {
    local path=$1 file
    mkdir -p "$path"
    bridge shell am force-stop "$app"
    for file in mochy.db mochy.db-wal; do
        if bridge shell test -f "$appdata/databases/$file"; then
            bridge pull "$appdata/databases/$file" "$path/$file" > /dev/null
        fi
    done
    [[ -s "$path/mochy.db" ]]
}

start() {
    local label=$1
    bridge shell am start -W -a android.intent.action.MAIN -n "$activity" | tee "$evidence/start-$label.txt"
    sleep 7
    if [[ "$label" == clean-install ]] && bridge shell dumpsys activity activities | grep -E 'ResumedActivity.*permissioncontroller' >/dev/null; then
        python3 "$review/android_ui.py" "$evidence/clean-install-ui" notification-permission
    fi
    bridge shell dumpsys activity activities | grep -E 'mResumedActivity.*app\.opus\.music|topResumedActivity.*app\.opus\.music' > "$evidence/resumed-$label.txt"
    bridge exec-out screencap -p > "$evidence/app-$label.png"
}

install "$base_apk" "$from_code"
bridge shell pm grant "$app" android.permission.POST_NOTIFICATIONS
QA_VARIANT="$variant" QA_BASE_CODE="$from_code" python3 - "$fixture" <<'PYTHON'
import os
import runpy
from pathlib import Path
from sys import argv
fixture = runpy.run_path("scripts/qa/seed_vintage_capture.py")
path = Path(argv[1]) / "settings.preferences_pb"
with path.open("ab") as target:
    entry = fixture["entry"]
    value = fixture["bytes_field"]
    target.write(entry("persistentQueue", b"\x08\x01"))
    target.write(entry("lyricsProvider", value(5, b"YOULYPLUS")))
    if (os.environ["QA_VARIANT"], os.environ["QA_BASE_CODE"]) == ("arm64", "1017"):
        target.write(entry("lyricsProviderOrder", value(5, b"LrcLib,BetterLyrics")))
        target.write(entry("lyricsOrderOverride", b"\x08\x01"))
PYTHON
sed -i 's/name="vintage" value="true"/name="vintage" value="false"/' "$fixture/opus_interface_mode.xml"
bridge push "$fixture" /data/local/tmp/opus-fixture >/dev/null
bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
  mkdir -p '$appdata/files/datastore' '$appdata/no_backup' '$appdata/shared_prefs' && \
  cp /data/local/tmp/opus-fixture/settings.preferences_pb '$appdata/files/datastore/' && \
  cp /data/local/tmp/opus-fixture/setup_wizard_completed '$appdata/no_backup/' && \
  cp /data/local/tmp/opus-fixture/*.xml '$appdata/shared_prefs/' && \
  chown -R \"\$uid:\$uid\" '$appdata/files' '$appdata/no_backup' '$appdata/shared_prefs' && \
  restorecon -RF '$appdata/files' '$appdata/no_backup' '$appdata/shared_prefs'"
start "$from_code"
base_db="$RUNNER_TEMP/baseline-db"
snapshot "$base_db"
python3 "$review/check_database.py" seed "$base_db/mochy.db" "$review/seed.sql"
python3 "$review/check_database.py" snapshot "$base_db/mochy.db" "$review/seed.sql" > "$evidence/library-before.json"
bridge push "$base_db/mochy.db" /data/local/tmp/opus-seeded.db > /dev/null
bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
  cp /data/local/tmp/opus-seeded.db '$appdata/databases/mochy.db' && \
  rm -f '$appdata/databases/mochy.db-wal' '$appdata/databases/mochy.db-shm' && \
  chown \"\$uid:\$uid\" '$appdata/databases/mochy.db' && restorecon '$appdata/databases/mochy.db'"

baseline_export_ok=true
if [[ "$variant" == universal && "$from_code" == 1018 ]]; then
    start baseline-export
    python3 "$review/android_ui.py" "$evidence/ui" baseline-export || baseline_export_ok=false
    bridge shell am force-stop "$app"
fi
bridge push "$review/playback_queue.json" /data/local/tmp/opus-queue.json >/dev/null
bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
  cp /data/local/tmp/opus-queue.json '$appdata/files/playback_queue.json' && \
  chown \"\$uid:\$uid\" '$appdata/files/playback_queue.json' && restorecon '$appdata/files/playback_queue.json'"
install "$candidate" 1019
bridge pull "$appdata/files/playback_queue.json" "$evidence/queue-before-launch.json" >/dev/null
cmp "$review/playback_queue.json" "$evidence/queue-before-launch.json"
start 1019
bridge shell dumpsys media_session > "$evidence/media-session-after-upgrade.txt"
snapshot "$RUNNER_TEMP/candidate-db"
bridge pull "$appdata/files/playback_queue.json" "$evidence/queue-after-launch.json" >/dev/null
python3 - "$evidence" <<'PYTHON'
import json
from pathlib import Path
from sys import argv
folder = Path(argv[1])
queues = [json.loads((folder / f"queue-{phase}-launch.json").read_text()) for phase in ("before", "after")]
for q in queues:
    assert q["index"] == 1, q["index"]
    assert q["finiteCollection"] and q["shuffle"], q.get("title")
    assert [entry["id"] for entry in q["entries"]] == ["euurUq0YNbk", "5GAjsDoTkZs"], len(q["entries"])
assert abs(queues[1]["position"] - queues[0]["position"]) <= 1_000, [q["position"] for q in queues]
session = (folder / "media-session-after-upgrade.txt").read_text()
assert "state=PAUSED(2), position=12345" in session and "description=PERDISTE EL EMMY., Álvaro Díaz, Tainy" in session
print("Saved queue entries, index and position survived installation and launch.")
PYTHON
python3 "$review/check_database.py" snapshot "$RUNNER_TEMP/candidate-db/mochy.db" "$review/seed.sql" > "$evidence/library-after.json"
python3 - "$evidence" "$from_code" <<'PY'
import json
from pathlib import Path
import sys
root = Path(sys.argv[1]); code = sys.argv[2]
before = json.loads((root/'library-before.json').read_text())
after = json.loads((root/'library-after.json').read_text())
assert before.pop('schema') == (47 if code == '1017' else 48)
assert after.pop('schema') == 48
before.pop('credits')
credits = after.pop('credits')
assert [credit[2] for credit in credits] == [
    'UCoHRmfxqEHTHoNTddLS3ErQ', 'UCeN6GRz4bN054slorYxms0w',
    'UCoHRmfxqEHTHoNTddLS3ErQ', 'UCdZtwhUvPz7akSSIbsG1VJA',
], credits
assert before == after
print('Upgrade preserved the test playlist, favorites, history, manual credits and database integrity.')
PY
if [[ "$variant" == universal && "$from_code" == 1018 ]]; then
    ui_failure=0
    "$baseline_export_ok" || ui_failure=1
    start profile
    if python3 "$review/android_ui.py" "$evidence/ui"; then
        for source in baseline candidate; do
            if [[ "$source" == baseline && "$baseline_export_ok" == false ]]; then continue; fi
            bridge shell am force-stop "$app"
            start "restore-$source"
            if python3 "$review/android_ui.py" "$evidence/ui" "restore-$source"; then
                snapshot "$RUNNER_TEMP/restored-$source-db"
                python3 "$review/check_database.py" snapshot "$RUNNER_TEMP/restored-$source-db/mochy.db" "$review/seed.sql" > "$evidence/library-restored-$source.json"
                cmp "$evidence/library-after.json" "$evidence/library-restored-$source.json" || ui_failure=1
            else
                ui_failure=1
            fi
        done
    else
        ui_failure=1
    fi
    python3 "$review/android_ui.py" "$evidence/theme-ui" profile-themes || ui_failure=1
    bridge shell am force-stop "$app"
    start collection-search
    python3 "$review/android_ui.py" "$evidence/library-ui" library || ui_failure=1
    bridge shell am force-stop "$app"
    start recording-credits
    python3 "$review/android_ui.py" "$evidence/credits-ui" playlist-credits || ui_failure=1
    python3 "$review/android_ui.py" "$evidence/album-ui" album || ui_failure=1
    python3 "$review/android_ui.py" "$evidence/release-types-ui" release-types || ui_failure=1
    bridge shell am force-stop "$app"
    start lyrics-default
    python3 "$review/android_ui.py" "$evidence/lyrics-ui" lyrics-default || ui_failure=1
    bridge uninstall "$app"
    install "$candidate" 1019
    start clean-install
    exit "$ui_failure"
fi

if [[ "$variant" == arm64 && "$from_code" == 1017 ]]; then
    start lyrics-manual
    lyrics_failure=0
    python3 "$review/android_ui.py" "$evidence/lyrics-ui" lyrics-manual || lyrics_failure=1
    bridge uninstall "$app"
    install "$candidate" 1019
    start clean-install
    exit "$lyrics_failure"
fi
