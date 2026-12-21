"""Exercise the APK's visible controls on the disposable Android QA device."""
import re
import json
import io
import hashlib
import tempfile
import zipfile
import subprocess
import sys
import time
from pathlib import Path
from xml.etree import ElementTree as ET

EVIDENCE = Path(sys.argv[1])
EVIDENCE.mkdir(parents=True, exist_ok=True)
MODE = sys.argv[2] if len(sys.argv) > 2 else "candidate"


def adb(*args, timeout=20):
    return subprocess.check_output(["adb", *args], timeout=timeout)


def layout():
    adb("shell", "uiautomator", "dump", "/data/local/tmp/opus-qa.xml", timeout=22)
    return ET.fromstring(adb("shell", "cat", "/data/local/tmp/opus-qa.xml"))


def bounds(node):
    return tuple(int(value) for value in re.findall(r"\d+", node.get("bounds", "")))


def matched(tree, words):
    words = [word.casefold() for word in words]
    return [node for node in tree.iter("node") if any(
        candidate.casefold() in words for candidate in (node.get("text", ""), node.get("content-desc", ""))
    ) and len(bounds(node)) == 4 and bounds(node)[2] > bounds(node)[0] and bounds(node)[3] > bounds(node)[1]]


def wait_for(*words, swipe=False):
    for attempt in range(5):
        try:
            tree = layout()
            choices = matched(tree, words)
            if swipe:
                choices = [node for node in choices if node.get("package") != "app.opus.music" or
                           (bounds(node)[1] + bounds(node)[3]) // 2 < 1315]
            if choices:
                return tree, min(choices, key=lambda node: bounds(node)[1])
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        if swipe:
            adb("shell", "input", "swipe", "360", "1110", "360", "480", "350")
        time.sleep(1)
    raise AssertionError(f"Android control not found: {words}")


def tap(*words, swipe=False):
    node = wait_for(*words, swipe=swipe)[1]
    left, top, right, bottom = bounds(node)
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
    time.sleep(0.7)


def capture(name):
    (EVIDENCE / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))
    try:
        ET.ElementTree(layout()).write(EVIDENCE / (name + ".xml"), encoding="utf-8")
    except (subprocess.SubprocessError, ET.ParseError):
        pass


def back():
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(0.6)


def transfer():
    tap("Profile")
    wait_for("General", swipe=True)
    tap("Import and export profile", swipe=True)
    wait_for("Export user data")


def archives():
    paths = adb("shell", "find /storage/emulated/0/ -maxdepth 4 -type f -name 'opus-export-*.zip' 2>/dev/null || true")
    return set(paths.decode().splitlines())


def export_archive(label):
    prior = archives()
    tap("Export user data")
    picker = layout()
    assert any("opus-export-" in node.get("text", "") for node in picker.iter("node"))
    capture(f"export-{label}-document-picker")
    tap("Save")
    for _ in range(15):
        new = archives() - prior
        if len(new) == 1:
            source = new.pop()
            with tempfile.TemporaryDirectory() as directory:
                local_file = Path(directory) / "export.zip"
                adb("pull", source, str(local_file), timeout=45)
                data = local_file.read_bytes()
            try:
                with zipfile.ZipFile(io.BytesIO(data)) as archive:
                    assert archive.testzip() is None
                    entries = archive.namelist()
                break
            except zipfile.BadZipFile:
                pass
        time.sleep(1)
    else:
        (EVIDENCE / f"export-{label}-paths.txt").write_text("\n".join(sorted(archives())))
        raise AssertionError("The Android exporter did not finish a valid opus-export ZIP")
    (EVIDENCE / f"export-{label}.json").write_text(json.dumps({
        "filename": Path(source).name, "bytes": len(data),
        "sha256": hashlib.sha256(data).hexdigest(), "entries": entries,
    }, indent=2))
    return Path(source).name


def restore_archive(filename):
    tap("Import user data")
    wait_for("Replace your library?")
    capture("restore-warning")
    tap("Pick the .zip")
    try:
        tap(filename)
    except AssertionError:
        tap("Show roots", "Show navigation drawer")
        tap("Downloads", "Documents")
        tap(filename)
    time.sleep(6)
    wait_for("Profile")


def exercise_collection_search():
    tap("Library", "Your library")
    wait_for("Library")
    tap("Search", "Search this list", "Search this collection", swipe=True)
    wait_for("Close search")
    adb("shell", "input", "text", "OPUS")
    wait_for("OPUS 1.3.1 QA")
    capture("library-search")
    tap("Close search")
    wait_for("Search", "Search this list", "Search this collection", swipe=True)


def exercise_playlist_credits():
    tap("Library", "Your library")
    tap("Search", "Search this list", "Search this collection", swipe=True)
    wait_for("Close search")
    adb("shell", "input", "text", "OPUS")
    tap("OPUS 1.3.1 QA")
    tree, _ = wait_for("MALASNOTICIAS.", swipe=True)
    rows = [node.get("text", "") for node in tree.iter("node")]
    assert any("Álvaro Díaz, LATIN MAFIA" in row for row in rows), rows
    capture("playlist-recording-credits")


def exercise_profile_themes():
    try:
        for mode in ("yes", "no"):
            adb("shell", "cmd", "uimode", "night", mode)
            time.sleep(1)
            adb("shell", "am", "force-stop", "app.opus.music")
            adb("shell", "am", "start", "-W", "-a", "android.intent.action.MAIN", "-n",
                "app.opus.music/com.mochyy.mochymusic.IconDefault")
            tap("Profile")
            tap("Vintage mode", "Vintage Mode", swipe=True)
            wait_for("Playback and navigation", swipe=True)
            capture(f"vintage-{mode}")
            tap("Back")
            tap("Import and export profile", swipe=True)
            wait_for("Moving to a new phone?")
            capture(f"transfer-{mode}")
    finally:
        adb("shell", "cmd", "uimode", "night", "auto")


def open_catalogue(kind, identifier):
    adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d",
        f"https://music.youtube.com/{kind}/{identifier}", "-n", "app.opus.music/com.mochyy.mochymusic.IconDefault")


def exercise_release_types():
    for key, identifier, heading in (
        ("album", "MPREb_tZC7e1H5mfm", "END OF ALBUM"),
        ("ep", "MPREb_TEbD3MOkm5G", "END OF EP"),
    ):
        open_catalogue("browse", identifier)
        wait_for(heading, swipe=True)
        capture(f"release-type-{key}")
    open_catalogue("channel", "UCiY3z8HAGD6BlSNKVn2kSvQ")
    wait_for("Latest release", swipe=True)
    tree = layout()
    assert not matched(tree, ("Publication", "Release"))
    capture("latest-release")


def exercise_lyrics_order(expected):
    tap("Profile")
    tap("Open settings", swipe=True)
    tap("App behaviour", "App behavior", swipe=True)
    tap("Search settings")
    adb("shell", "input", "text", "lyrics")
    wait_for("Override lyrics sorting")
    back()
    tap("Override lyrics sorting")
    for _ in range(4):
        tree = layout()
        known = matched(tree, ("Apple Music", "Unison", "YouLyPlus", "LrcLib"))
        if len(known) >= 2:
            first = min(known, key=lambda node: bounds(node)[1])
            assert expected.casefold() in ((first.get("text") or "") + (first.get("content-desc") or "")).casefold()
            capture("lyrics-provider-order")
            return
        time.sleep(1)
    raise AssertionError("The lyrics provider order sheet was not visible")


def exercise_album():
    adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d",
        "https://music.youtube.com/browse/MPREb_tZC7e1H5mfm", "-n", "app.opus.music/com.mochyy.mochymusic.IconDefault")
    wait_for("DeBÍ TiRAR MáS FOToS", swipe=True)
    capture("album-edition")
    tap("Search", "Search this list", "Search this collection", swipe=True)
    wait_for("Close search")
    adb("shell", "input", "text", "COCO")
    wait_for("PIToRRO DE COCO")
    capture("album-search")
    tap("Close search")
    for _ in range(2):
        adb("shell", "input", "swipe", "350", "1080", "350", "330", "380")
    tree, title = wait_for("DeBÍ TiRAR MáS FOToS")
    left, top, right, bottom = bounds(title)
    assert top < 160 and abs((left + right) / 2 - 360) < 18
    capture("album-collapsed-header")
    adb("shell", "input", "swipe", "350", "360", "350", "1420", "450")
    tap("PIToRRO DE COCO", swipe=True)
    session = ""
    for _ in range(7):
        session = adb("shell", "dumpsys", "media_session").decode()
        if "PIToRRO DE COCO" in session and "state=PLAYING(3)" in session:
            break
        time.sleep(2)
    (EVIDENCE / "album-playback.txt").write_text(session)
    capture("album-playback")
    assert "PIToRRO DE COCO" in session and "state=PLAYING(3)" in session


def exercise_album_stream():
    open_catalogue("browse", "MPREb_tZC7e1H5mfm")
    wait_for("DeBÍ TiRAR MáS FOToS")
    tap("PIToRRO DE COCO", swipe=True)
    for _ in range(8):
        dump = adb("shell", "dumpsys", "media_session").decode()
        session = re.search(r"package=app\.opus\.music\b(?:(?!\n\s*package=).)*", dump, re.S)
        evidence = session[0] if session else dump
        (EVIDENCE / "album-stream-session.txt").write_text(evidence)
        if "PIToRRO DE COCO" in evidence and "state=PLAYING(3)" in evidence:
            capture("album-stream-playing")
            return
        time.sleep(2)
    raise AssertionError("Android did not confirm playback of this recording in the album")


def main():
    if MODE == "notification-permission":
        capture("android-notification-permission")
        tap("Allow", "Don't allow")
        return
    if MODE == "release-types":
        exercise_release_types()
        return
    if MODE in {"lyrics-default", "lyrics-manual"}:
        exercise_lyrics_order("Apple Music" if MODE == "lyrics-default" else "LrcLib")
        return
    if MODE == "library":
        exercise_collection_search()
        return
    if MODE == "playlist-credits":
        exercise_playlist_credits()
        return
    if MODE == "profile-themes":
        exercise_profile_themes()
        return
    if MODE == "album":
        exercise_album()
        return
    if MODE == "album-stream":
        exercise_album_stream()
        return
    if MODE in {"restore-baseline", "restore-candidate"}:
        label = MODE.removeprefix("restore-")
        filename = json.loads((EVIDENCE / f"export-{label}.json").read_text())["filename"]
        transfer()
        restore_archive(filename)
        capture(f"restored-{label}-backup")
        return
    if MODE == "baseline-export":
        transfer()
        export_archive("baseline")
        return

    tap("Profile")
    wait_for("General", swipe=True)
    capture("profile-general")
    tap("Vintage mode", "Vintage Mode", swipe=True)
    wait_for("Playback and navigation", swipe=True)
    capture("vintage-information")
    tap("Playback and navigation")
    before = layout()
    assert any("connect the library" in node.get("text", "").lower() for node in before.iter("node"))
    capture("vintage-expanded")
    tap("Playback and navigation")
    after = layout()
    assert not any("connect the library" in node.get("text", "").lower() for node in after.iter("node"))
    tap("Back")
    tap("Import and export profile", swipe=True)
    wait_for("Moving to a new phone?")
    wait_for("Take everything with you")
    capture("profile-transfer")
    tap("Export user data")
    picker = layout()
    assert any("opus-export-" in node.get("text", "") for node in picker.iter("node"))
    capture("export-picker")
    back()
    wait_for("Export user data")
    export_archive("candidate")
    print("Profile, Vintage information, export cancellation and actual ZIP creation checked.")


try:
    main()
except Exception:
    capture("ui-failure-state")
    raise
