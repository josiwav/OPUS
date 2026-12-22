#!/usr/bin/env bash
set -euo pipefail

variant=$QA_VARIANT
from_code=1020
to_code=1021
version=1.4.0
if [[ "${QA_RELEASE:-}" == 1.4.1 ]]; then
    from_code=1021
    to_code=1022
    version=1.4.1
elif [[ "${QA_RELEASE:-}" == 1.4.1-1023 ]]; then
    from_code=1022
    to_code=1023
    version=1.4.1
fi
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
review=scripts/release/opus_140_android
candidate="release/OPUS-$version-$variant-foss.apk"
base_apk=$(find baseline -maxdepth 1 -name "OPUS-*-$variant-foss.apk" -type f)
[[ -f "$base_apk" && -f "$candidate" ]]
abi=()
if [[ "$variant" == arm64 ]]; then abi=(--abi arm64-v8a); else abi=(--abi x86_64); fi
mkdir -p "$evidence" "$ANDROID_AVD_HOME"
(cd release && sha256sum --check --strict SHA256SUMS) | tee "$evidence/candidate-checksums.txt"
(cd baseline && sha256sum --check --strict SHA256SUMS) | tee "$evidence/baseline-checksums.txt"

[[ -c /dev/kvm ]]
sudo chmod a+rw /dev/kvm
set +o pipefail
yes | "$sdkmanager" --licenses > /dev/null
set -o pipefail
"$sdkmanager" --install emulator "$boot_image"
"$ANDROID_HOME/emulator/emulator" -accel-check | tee "$evidence/acceleration.txt"
printf 'no\n' | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd -n OpusReview -k "$boot_image"
"$ANDROID_HOME/emulator/emulator" -avd OpusReview -port 5554 -no-window -no-snapshot -no-boot-anim \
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

restore_fixture_database() {
    bridge push "$1" /data/local/tmp/opus-seeded.db > /dev/null
    bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
      cp /data/local/tmp/opus-seeded.db '$appdata/databases/mochy.db' && \
      rm -f '$appdata/databases/mochy.db-wal' '$appdata/databases/mochy.db-shm' && \
      chown \"\$uid:\$uid\" '$appdata/databases/mochy.db' && restorecon '$appdata/databases/mochy.db'"
}

restore_fixture_audio() {
    bridge push "$fixture/opus-revision-tone.wav" /data/local/tmp/opus-revision-tone.wav >/dev/null
    bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
      cp /data/local/tmp/opus-revision-tone.wav '$appdata/files/opus-revision-tone.wav' && \
      chown \"\$uid:\$uid\" '$appdata/files/opus-revision-tone.wav' && restorecon '$appdata/files/opus-revision-tone.wav'"
}

restore_fixture_preferences() {
    local file
    bridge shell mkdir -p /data/local/tmp/opus-fixture
    for file in settings.preferences_pb setup_wizard_completed opus_interface_mode.xml podium_guide.xml; do
        bridge push "$1/$file" "/data/local/tmp/opus-fixture/$file" >/dev/null
    done
    bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
      mkdir -p '$appdata/files/datastore' '$appdata/no_backup' '$appdata/shared_prefs' && \
      cp /data/local/tmp/opus-fixture/settings.preferences_pb '$appdata/files/datastore/' && \
      cp /data/local/tmp/opus-fixture/setup_wizard_completed '$appdata/no_backup/' && \
      cp /data/local/tmp/opus-fixture/*.xml '$appdata/shared_prefs/' && \
      chown -R \"\$uid:\$uid\" '$appdata/files' '$appdata/no_backup' '$appdata/shared_prefs' && \
      restorecon -RF '$appdata/files' '$appdata/no_backup' '$appdata/shared_prefs'"
}

start() {
    local label=$1
    bridge shell am start -W -a android.intent.action.MAIN -n "$activity" | tee "$evidence/start-$label.txt" || return
    sleep 7
    bridge exec-out screencap -p > "$evidence/app-$label.png" || return
    bridge shell dumpsys activity activities | grep -E 'mResumedActivity.*app\.opus\.music|topResumedActivity.*app\.opus\.music' > "$evidence/resumed-$label.txt"
}

test_result=0
if [[ "$to_code" == 1023 && "${QA_REVISION_DETAILS:-false}" == true ]]; then
    install "$candidate" "$to_code"
    bridge shell pm grant "$app" android.permission.POST_NOTIFICATIONS
    python3 "$review/seed_preferences.py" "$fixture"
    restore_fixture_preferences "$fixture"
    start details-fixture
    details_db="$RUNNER_TEMP/details-db"
    snapshot "$details_db"
    python3 "$review/check_database.py" seed "$details_db/mochy.db" "$review/seed.sql"
    python3 scripts/release/opus_141_android.py fixture "$details_db/mochy.db" baseline
    python3 scripts/release/opus_141_android.py fixture "$details_db/mochy.db" linked
    python3 scripts/release/opus_141_android.py revision-audio "$details_db/mochy.db" "$fixture/opus-revision-tone.wav"
    restore_fixture_database "$details_db/mochy.db"
    restore_fixture_audio
    python3 scripts/release/opus_141_android.py screen "$evidence/functional" revision-details
    exit
fi
if [[ "$to_code" == 1022 && "${QA_REMAINING:-false}" == true ]]; then
    install "$candidate" "$to_code"
    bridge shell pm grant "$app" android.permission.POST_NOTIFICATIONS
    python3 "$review/seed_preferences.py" "$fixture"
    restore_fixture_preferences "$fixture"
    start favorites-fixture
    favorite_db="$RUNNER_TEMP/favorites-db"
    snapshot "$favorite_db"
    python3 scripts/release/opus_141_android.py fixture "$favorite_db/mochy.db" baseline
    python3 scripts/release/opus_141_android.py fixture "$favorite_db/mochy.db" linked
    restore_fixture_database "$favorite_db/mochy.db"
    start favorites-test
    python3 scripts/release/opus_141_android.py screen "$evidence/functional" remaining
    exit
fi
if [[ "$to_code" -ge 1022 ]]; then
    install "$candidate" "$to_code"
    cp "$evidence/installed-$to_code.txt" "$evidence/installed-clean.txt"
    bridge shell pm grant "$app" android.permission.POST_NOTIFICATIONS
    start clean-install || test_result=$?
    bridge shell am force-stop "$app"
    python3 "$review/seed_preferences.py" "$fixture"
    restore_fixture_preferences "$fixture"
    start clean-settings || test_result=$?
    python3 scripts/release/opus_141_android.py screen "$evidence/clean-functional" clean || test_result=$?
    snapshot "$RUNNER_TEMP/clean-db" || test_result=$?
    python3 scripts/release/opus_141_android.py verify "$RUNNER_TEMP/clean-db/mochy.db" "$evidence/clean-schema.json" || test_result=$?
    bridge uninstall "$app"
fi
install "$base_apk" "$from_code"
bridge shell pm grant "$app" android.permission.POST_NOTIFICATIONS
if [[ "$to_code" -ge 1022 ]]; then
    bridge shell cmd connectivity airplane-mode enable
    python3 scripts/release/opus_141_android.py preference "$fixture"
else
    python3 "$review/seed_preferences.py" "$fixture"
fi
bridge shell setprop log.tag.AlbumAudio DEBUG
bridge shell setprop log.tag.ArtistPortrait DEBUG
restore_fixture_preferences "$fixture"
start "$from_code"
base_db="$RUNNER_TEMP/baseline-db"
snapshot "$base_db"
python3 "$review/check_database.py" seed "$base_db/mochy.db" "$review/seed.sql"
if [[ "$to_code" -ge 1022 ]]; then
    python3 scripts/release/opus_141_android.py fixture "$base_db/mochy.db" baseline
fi
queue_fixture="$review/playback_queue.json"
if [[ "$to_code" == 1023 ]]; then
    python3 scripts/release/opus_141_android.py fixture "$base_db/mochy.db" linked
    python3 scripts/release/opus_141_android.py revision-audio "$base_db/mochy.db" "$fixture/opus-revision-tone.wav"
    python3 scripts/release/opus_141_android.py revision-inventory "$base_db/mochy.db" > "$evidence/identity-before.json"
    restore_fixture_audio
    queue_fixture="$fixture/playback_queue.json"
    jq '.title = "OPUS Revision QA Album" | del(.playlistId)
       | .entries[0].id = "QaToneAa001" | .entries[0].title = "QA Reference Tone"
       | .entries[1].id = "QaToneDu001" | .entries[1].title = "QA Duo Tone"
       | .entries[] |= (.duration = 60 | .album = {id: "LOCAL_QA_REVISION", title: "OPUS Revision QA Album"}
         | .localUri = "file:///data/user/0/app.opus.music/files/opus-revision-tone.wav")' \
       "$review/playback_queue.json" > "$queue_fixture"
fi
python3 "$review/check_database.py" snapshot "$base_db/mochy.db" "$review/seed.sql" > "$evidence/library-before.json"
restore_fixture_database "$base_db/mochy.db"

bridge push "$queue_fixture" /data/local/tmp/opus-queue.json >/dev/null
bridge shell "uid=\$(stat -c '%u' '$appdata'); test \"\$uid\" -ge 10000 && \
  cp /data/local/tmp/opus-queue.json '$appdata/files/playback_queue.json' && \
  chown \"\$uid:\$uid\" '$appdata/files/playback_queue.json' && restorecon '$appdata/files/playback_queue.json'"
install "$candidate" "$to_code"
bridge pull "$appdata/files/playback_queue.json" "$evidence/queue-before-launch.json" >/dev/null
cmp "$queue_fixture" "$evidence/queue-before-launch.json"
start "$to_code"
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
    assert [entry["id"] for entry in q["entries"]] == [entry["id"] for entry in queues[0]["entries"]]
assert abs(queues[1]["position"] - queues[0]["position"]) <= 1_000, [q["position"] for q in queues]
session = (folder / "media-session-after-upgrade.txt").read_text()
assert "state=PAUSED(2), position=12345" in session and "description=" + queues[0]["entries"][1]["title"] in session
print("Saved queue entries, index and position survived installation and launch.")
PYTHON
python3 "$review/check_database.py" snapshot "$RUNNER_TEMP/candidate-db/mochy.db" "$review/seed.sql" > "$evidence/library-after.json"
python3 - "$evidence" "$to_code" <<'PY'
import json
from pathlib import Path
import sys
root = Path(sys.argv[1])
before = json.loads((root/'library-before.json').read_text())
after = json.loads((root/'library-after.json').read_text())
assert before.pop('schema') == (49 if sys.argv[2] == '1023' else 48)
assert after.pop('schema') == (49 if sys.argv[2] in ('1022', '1023') else 48)
assert before == after
print('Upgrade preserved the test playlist, favorites, history, manual credits and database integrity.')
PY
if [[ "$to_code" -ge 1022 ]]; then
    bridge pull "$appdata/files/datastore/settings.preferences_pb" "$RUNNER_TEMP/after.preferences_pb" >/dev/null
    python3 scripts/release/opus_141_android.py preference "$fixture" "$RUNNER_TEMP/after.preferences_pb" | tee "$evidence/blur-after-upgrade.txt"
    python3 scripts/release/opus_141_android.py verify "$RUNNER_TEMP/candidate-db/mochy.db" "$evidence/upgrade-schema.json"
    screen_mode=functional
    if [[ "$to_code" == 1023 ]]; then
        python3 scripts/release/opus_141_android.py revision-inventory "$RUNNER_TEMP/candidate-db/mochy.db" > "$evidence/identity-after.json"
        cmp "$evidence/identity-before.json" "$evidence/identity-after.json"
        original_tone=$(sha256sum "$fixture/opus-revision-tone.wav" | cut -d ' ' -f1)
        installed_tone=$(bridge shell sha256sum "$appdata/files/opus-revision-tone.wav" | cut -d ' ' -f1)
        [[ "$original_tone" == "$installed_tone" ]]
        printf '%s  opus-revision-tone.wav\n' "$installed_tone" > "$evidence/local-audio-after-upgrade.txt"
        screen_mode=revision
    else
        python3 scripts/release/opus_141_android.py fixture "$RUNNER_TEMP/candidate-db/mochy.db" linked
        restore_fixture_database "$RUNNER_TEMP/candidate-db/mochy.db"
    fi
    bridge shell cmd connectivity airplane-mode disable
    start functional-tests
    python3 scripts/release/opus_141_android.py screen "$evidence/functional" "$screen_mode" || test_result=$?
    exit "$test_result"
else
    start functional-tests
    python3 "$review/android_ui.py" "$evidence/functional"
fi
