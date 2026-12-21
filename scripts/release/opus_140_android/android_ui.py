"""Drive the released application on the disposable Android QA runner."""

import re
import json
import subprocess
import sys
import time
from pathlib import Path
from xml.etree import ElementTree as ET

EVIDENCE = Path(sys.argv[1])
EVIDENCE.mkdir(parents=True, exist_ok=True)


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


APP = "app.opus.music"
ACTIVITY = APP + "/com.mochyy.mochymusic.IconDefault"
TAINY = "UCeN6GRz4bN054slorYxms0w"
ALVARO = "UCoHRmfxqEHTHoNTddLS3ErQ"
OMAKASE = "MPREb_MGCxsmXaPds"
EP = "MPREb_TEbD3MOkm5G"


def launch(path=None):
    if path is None:
        adb("shell", "am", "force-stop", APP)
        adb("shell", "am", "start", "-W", "-a", "android.intent.action.MAIN", "-n", ACTIVITY)
    else:
        adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d",
            "https://music.youtube.com/" + path, "-n", ACTIVITY)
    time.sleep(2)


def swipe_up():
    adb("shell", "input", "swipe", "355", "1080", "355", "320", "380")


def song_played(track, label, edition=False):
    started = None
    session = ""
    try:
        for _ in range(20):
            dump = adb("shell", "dumpsys", "media_session").decode()
            found = re.search(r"package=app\.opus\.music\b(?:(?!\n\s*package=).)*", dump, re.S)
            session = found[0] if found else ""
            state = re.search(r"state=PLAYING\(3\), position=(\d+)", session)
            if track.casefold() in session.casefold() and state:
                position = int(state[1])
                if started is None:
                    started = (position, time.monotonic())
                elif position > started[0] or time.monotonic() - started[1] >= 4:
                    break
            else:
                started = None
            time.sleep(2)
        else:
            raise AssertionError(f"Playback was not sustained for {track}")
        adb("shell", "input", "keyevent", "KEYCODE_MEDIA_PAUSE")
        for _ in range(5):
            dump = adb("shell", "dumpsys", "media_session").decode()
            paused = re.search(r"package=app\.opus\.music\b(?:(?!\n\s*package=).)*", dump, re.S)
            snapshot = paused[0] if paused else ""
            position = re.search(r"state=PAUSED\(2\), position=(\d+)", snapshot)
            if position and track.casefold() in snapshot.casefold() and int(position[1]) >= started[0] + 800:
                session += "\nConfirmed position after pause:\n" + snapshot
                break
            time.sleep(1)
        else:
            raise AssertionError(f"Android did not confirm playback position advancing for {track}")
        if edition:
            log = adb("logcat", "-d", "-s", "AlbumAudio:D").decode()
            (EVIDENCE / f"{label}-provider.txt").write_text(log)
            assert re.search(r"edition=MPRE\S+ track=\S+ decision=(same-recording|catalogue-audio|canonical-audio|confirmed-recording)", log), "An album audio identity was not confirmed"
    finally:
        (EVIDENCE / f"{label}-session.txt").write_text(session)
        capture(label)


def clear_album_trace():
    adb("logcat", "-c")


def data_tracks():
    launch("channel/" + TAINY)
    tap("DATA", swipe=True)
    wait_for("obstáculo", swipe=True)
    clear_album_trace()
    tap("obstáculo", swipe=True)
    song_played("obstáculo", "data-obstaculo", edition=True)
    clear_album_trace()
    tap("Todavía", swipe=True)
    song_played("Todavía", "data-second-track", edition=True)


def canonical_ep():
    launch("browse/" + EP)
    clear_album_trace()
    tap("Dualingo", swipe=True)
    song_played("Dualingo", "ep-dualingo", edition=True)


def same_track_from_playlist_and_album():
    launch()
    tap("Library", "Your library")
    tap("Search", "Search this list", "Search this collection", swipe=True)
    wait_for("Close search")
    adb("shell", "input", "text", "OPUS")
    tap("OPUS 1.3.1 QA")
    tap("MALASNOTICIAS.", swipe=True)
    song_played("MALASNOTICIAS", "playlist-malasnoticias")
    row = wait_for("MALASNOTICIAS.", swipe=True)[1]
    left, top, right, bottom = bounds(row)
    x, y = str((left + right) // 2), str((top + bottom) // 2)
    adb("shell", "input", "swipe", x, y, x, y, "850")
    tap("View album", swipe=True)
    wait_for("OMAKASE")
    clear_album_trace()
    tap("MALASNOTICIAS.", swipe=True)
    song_played("MALASNOTICIAS", "album-malasnoticias", edition=True)


def library_chrome():
    for night in ("yes", "no"):
        adb("shell", "cmd", "uimode", "night", night)
        launch()
        tap("Library", "Your library")
        capture(f"library-root-{night}")
        for label, words in (
            ("artists", ("Artists",)), ("albums", ("Albums",)),
            ("songs", ("Songs",)), ("playlists", ("Playlists",)),
            ("added", ("Recently added", "Recently Added")),
        ):
            tap(*words, swipe=True)
            capture(f"{label}-expanded-{night}")
            swipe_up()
            capture(f"{label}-collapsed-{night}")
            back()


def portraits():
    adb("logcat", "-c")
    prefs = "/data/user/0/app.opus.music/shared_prefs/opus_verified_artist_portraits.xml"
    first = None
    try:
        launch("channel/" + ALVARO)
        wait_for("Álvaro Díaz", "Alvaro Diaz")
        for _ in range(12):
            xml = adb("shell", "cat", prefs).decode(errors="replace") if adb("shell", f"test -f {prefs} && echo yes || true").strip() else ""
            if xml:
                first = ET.fromstring(xml).find(f"./string[@name='{ALVARO}']")
                if first is not None:
                    break
            time.sleep(2)
        assert first is not None and re.search(r"\|\d+\|https://[^/]+\.mzstatic\.com/", first.text or "")
        capture("artist-apple-online")
        adb("shell", "cmd", "connectivity", "airplane-mode", "enable")
        launch()
        launch("channel/" + ALVARO)
        wait_for("Álvaro Díaz", "Alvaro Diaz")
        capture("artist-apple-offline")
        after = ET.fromstring(adb("shell", "cat", prefs)).find(f"./string[@name='{ALVARO}']")
        assert after is not None and after.text == first.text
    finally:
        adb("shell", "cmd", "connectivity", "airplane-mode", "disable")
        (EVIDENCE / "artist-portrait-provider.txt").write_bytes(adb("logcat", "-d", "-s", "ArtistPortrait:D"))


def artist_capsule():
    for night in ("yes", "no"):
        adb("shell", "cmd", "uimode", "night", night)
        launch("channel/" + ALVARO)
        tree, label = wait_for("Top songs", "Popular songs", "Songs", swipe=True)
        label_y = bounds(label)[1]
        links = [node for node in matched(tree, ("See all", "More", "Show all", "Top songs"))
                 if abs(bounds(node)[1] - label_y) < 80]
        target = max(links, key=lambda node: bounds(node)[0]) if links else label
        left, top, right, bottom = bounds(target)
        adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
        wait_for("Top Álvaro Díaz songs", "Top Alvaro Diaz songs")
        capture(f"artist-capsule-expanded-{night}")
        swipe_up()
        capture(f"artist-capsule-collapsed-{night}")
        launch("browse/" + OMAKASE)
        wait_for("OMAKASE", swipe=True)
        swipe_up()
        capture(f"album-capsule-reference-{night}")


def main():
    results = {}
    try:
        for name, case in (
            ("R01-A DATA", data_tracks),
            ("R01-B playlist and View album", same_track_from_playlist_and_album),
            ("R01-C EP", canonical_ep),
            ("R02 artist portrait", portraits),
            ("R03 library headers", library_chrome),
            ("R04 artist capsule", artist_capsule),
        ):
            try:
                case()
                results[name] = {"status": "pass"}
            except (AssertionError, subprocess.SubprocessError, ET.ParseError) as error:
                results[name] = {"status": "blocked", "detail": str(error)}
                capture("blocked-" + name.split()[0])
            print(name, results[name], flush=True)
    finally:
        adb("shell", "cmd", "uimode", "night", "auto")
        (EVIDENCE / "results.json").write_text(json.dumps(results, ensure_ascii=False, indent=2))

    assert all(entry["status"] == "pass" for entry in results.values()), \
        "The signed APK did not complete its automated Android checks."


if __name__ == "__main__":
    main()
