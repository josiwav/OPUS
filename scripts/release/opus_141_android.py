"""Targeted Android evidence for the two signed OPUS 1.4.1 APKs."""

import json
import math
import re
import runpy
import sqlite3
import struct
import subprocess
import sys
import time
import wave
from array import array
from pathlib import Path
from xml.etree import ElementTree as ET


def preference(folder, actual=None):
    argv = sys.argv
    try:
        sys.argv = [argv[0], folder]
        fixture = runpy.run_path(str(Path(__file__).with_name("opus_140_android") / "seed_preferences.py"))
    finally:
        sys.argv = argv
    # DataStore PreferencesProto.Value.float is field 2, fixed32 wire type 5.
    record = fixture["entry"]("blurStrengthPx", b"\x15" + struct.pack("<f", 35))
    if actual is not None:
        assert record in Path(actual).read_bytes(), "Saved blur level 35 did not survive upgrade"
        print("Saved blur level 35 survived upgrade")
    else:
        settings = Path(folder) / "settings.preferences_pb"
        settings.write_bytes(settings.read_bytes() + record)


def verify_database(database, artifact):
    with sqlite3.connect(database) as db:
        evidence = {
            "schema": db.execute("PRAGMA user_version").fetchone()[0],
            "integrity": db.execute("PRAGMA integrity_check").fetchall(),
            "foreign_keys": db.execute("PRAGMA foreign_key_check").fetchall(),
            "recording_equivalence_columns": db.execute("PRAGMA table_info(song_recording_alias)").fetchall(),
            "recording_equivalence_indexes": db.execute("PRAGMA index_list(song_recording_alias)").fetchall(),
        }
    Path(artifact).write_text(json.dumps(evidence, indent=2) + "\n")
    assert evidence["schema"] == 49 and evidence["integrity"] == [("ok",)]
    assert not evidence["foreign_keys"]
    assert [column[1] for column in evidence["recording_equivalence_columns"]] == ["songId", "recordingId"]
    assert "index_song_recording_alias_recordingId" in {index[1] for index in evidence["recording_equivalence_indexes"]}


def seed_recordings(database, phase):
    """Exercise groups on Android with known test metadata and no catalogue assumptions."""
    with sqlite3.connect(database) as db:
        if phase == "baseline":
            db.execute("""
                INSERT INTO playlist(id,name,createdAt,lastUpdateTime,bookmarkedAt)
                VALUES ('PLqa141','Recording equivalence QA',1,1,1)
            """)
            db.execute("""
                INSERT INTO song(id,title,duration,liked,likedDate,totalPlayTime,isDownloaded)
                VALUES ('QaSongXX000','Equivalence 01 (Live)',180,1,1760000000125,0,0)
            """)
        for index in range(13):
            original = f"QaSongAA{index:03}"
            other = f"QaSongAB{index:03}"
            if phase == "baseline":
                for prefix, title in (
                    (original, f"Equivalence {index + 1:02}"),
                    (other, f"EQUIVALENCE {index + 1:02}"),
                ):
                    db.execute("""
                        INSERT INTO song(id,title,duration,liked,likedDate,totalPlayTime,isDownloaded)
                        VALUES (?, ?, 180, 1, ?, 0, 0)
                    """, (prefix, title, 1760000000100 + index))
                db.execute("INSERT INTO playlist_song_map(playlistId,songId,position) VALUES ('PLqa141',?,?)", (other, index))
            elif phase == "linked":
                db.executemany("INSERT INTO song_recording_alias(songId,recordingId) VALUES (?,?)",
                               ((original, original), (other, original)))
            else:
                raise ValueError(phase)
        db.commit()
        db.execute("PRAGMA wal_checkpoint(TRUNCATE)").fetchall()
        db.execute("PRAGMA journal_mode=DELETE").fetchall()

def seed_revision_audio(database, tone):
    """A local recording with two catalogue references. No network service is needed to play it."""
    release = "LOCAL_QA_REVISION"
    title = "OPUS Revision QA Album"
    records = (
        ("QaToneAa001", "QA Reference Tone", 1760000000250),
        ("QaToneAb001", "QA Reference Tone", 1760000000251),
        ("QaToneDu001", "QA Duo Tone", 1760000000252),
    )
    with sqlite3.connect(database) as db:
        db.execute("""
            INSERT INTO album(id,title,songCount,duration,lastUpdateTime,bookmarkedAt,inLibrary,isLocal,releaseKind)
            VALUES (?,?,2,120,1760000000250,1760000000250,1760000000250,1,'ALBUM')
        """, (release, title))
        for song_id, name, added in records:
            db.execute("""
                INSERT INTO song(id,title,duration,albumId,albumName,liked,likedDate,totalPlayTime,inLibrary,isLocal,localUri)
                VALUES (?,?,60,?,?,1,?,0,?,1,'file:///data/user/0/app.opus.music/files/opus-revision-tone.wav')
            """, (song_id, name, release, title, added, added))
            db.execute("INSERT INTO song_artist_map VALUES (?, 'UCoHRmfxqEHTHoNTddLS3ErQ', 0)", (song_id,))
        db.execute("INSERT INTO song_artist_map VALUES ('QaToneDu001', 'UCeN6GRz4bN054slorYxms0w', 1)")
        db.execute("INSERT INTO song_album_map VALUES ('QaToneAb001', ?, 0), ('QaToneDu001', ?, 1)", (release, release))
        db.execute("INSERT INTO song_recording_alias VALUES ('QaToneAa001','QaToneAa001'), ('QaToneAb001','QaToneAa001')")
        db.commit()
        db.execute("PRAGMA wal_checkpoint(TRUNCATE)").fetchall()
        db.execute("PRAGMA journal_mode=DELETE").fetchall()
    sample_rate = 16000
    sample = array("h", (int(2500 * math.sin(math.tau * 440 * i / sample_rate)
                             * (0.7 + 0.3 * math.sin(math.tau * 5 * i / sample_rate))) for i in range(sample_rate)))
    if sys.byteorder != "little":
        sample.byteswap()
    with wave.open(tone, "wb") as recording:
        recording.setparams((1, 2, sample_rate, 0, "NONE", "not compressed"))
        recording.writeframes(sample.tobytes() * 60)

def revision_inventory(database):
    with sqlite3.connect(database) as db:
        inventory = {
            "aliases": db.execute("SELECT songId,recordingId FROM song_recording_alias ORDER BY songId").fetchall(),
            "album": db.execute("""
                SELECT songId,`index` FROM song_album_map WHERE albumId='LOCAL_QA_REVISION' ORDER BY `index`
            """).fetchall(),
            "local_audio": db.execute("""
                SELECT id,albumId,localUri FROM song WHERE id LIKE 'QaTone%' ORDER BY id
            """).fetchall(),
            "playlist": db.execute("""
                SELECT songId,position FROM playlist_song_map WHERE playlistId='PLqa141' ORDER BY position
            """).fetchall(),
        }
    assert len(inventory["aliases"]) >= 28 and len(inventory["album"]) == 2
    assert len(inventory["local_audio"]) == 3 and len(inventory["playlist"]) == 13
    print(json.dumps(inventory, indent=2))


def screen(evidence, mode="functional"):
    sys.path.insert(0, str(Path(__file__).with_name("opus_140_android")))
    argv = sys.argv
    try:
        sys.argv = [argv[0], evidence]
        import android_ui as ui
    finally:
        sys.argv = argv

    def center(node):
        left, top, right, bottom = ui.bounds(node)
        return (left + right) // 2, (top + bottom) // 2

    def tap_node(node):
        x, y = center(node)
        ui.adb("shell", "input", "tap", str(x), str(y))
        time.sleep(0.8)

    def library():
        ui.launch()
        ui.tap("Library", "Your library")

    def blur():
        ui.launch()
        ui.tap("Home")
        ui.tap("Settings")
        ui.tap("Customisation", "Customize", swipe=True)
        query = next(node for node in ui.layout().iter("node") if node.get("class") == "android.widget.EditText")
        tap_node(query)
        ui.adb("shell", "input", "text", "Blur")
        ui.back()
        if mode == "clean":
            ui.wait_for("25px", swipe=True)
            ui.capture("factory-blur-25")
        else:
            ui.wait_for("35px", swipe=True)
            ui.capture("upgrade-blur-35")
            blur_tree, heading = ui.wait_for("Blur")
            resets = ui.matched(blur_tree, ("Reset to default",))
            assert resets, "Blur reset control wasn't exposed"
            tap_node(min(resets, key=lambda node: abs(center(node)[1] - center(heading)[1])))
            ui.wait_for("25px", swipe=True)
            ui.capture("reset-blur-25")

    def search_controls():
        for section in ("Playlists", "Artists", "Albums"):
            library()
            ui.capture("library-root")
            ui.tap(section, swipe=True)
            for mode in ("Show as a list", "Show as a grid"):
                ui.tap(mode)
                tree, target = ui.wait_for("Search this collection")
                title = sorted(ui.matched(tree, (section,)), key=lambda n: center(n)[1])[0]
                x_title, y_title = center(title)
                x_search, y_search = center(target)
                x_toggle, y_toggle = center(ui.matched(tree, (mode,))[0])
                assert abs(y_search - y_toggle) < 24, (section, y_search, y_toggle)
                if section == "Playlists":
                    assert x_toggle < x_search < 360, (section, x_toggle, x_search)
                else:
                    assert x_title < x_search < x_toggle and abs(y_title - y_search) < 36, (section, y_title, y_search)
                ui.capture(f"{section}-{mode.rsplit(' ', 1)[-1]}")
            ui.tap("Search this collection")
            ui.wait_for("Close search")
            ui.back()

    def favorite_group():
        def exact_favorite_count():
            return sum(node.get("class") != "android.widget.EditText" and
                       node.get("text", "").casefold() == "equivalence 01"
                       for node in ui.layout().iter("node"))

        def open_alias():
            library()
            ui.tap("Playlists", swipe=True)
            ui.tap("Recording equivalence QA", swipe=True)
            tree, row = ui.wait_for("EQUIVALENCE 01", swipe=True)
            _, row_y = center(row)
            options = [node for node in ui.matched(tree, ("More options",)) if abs(center(node)[1] - row_y) <= 30]
            assert len(options) == 1, "Cannot identify the favorite action menu for the alias row"
            tap_node(options[0])

        def open_likes():
            library()
            ui.tap("Liked", "Liked songs", swipe=True)
            ui.tap("Search this collection", "Search this playlist", "Search", swipe=True)
            ui.adb("shell", "input", "text", "Equivalence%s01")
            ui.wait_for("Equivalence 01 (Live)")

        open_likes()
        assert exact_favorite_count() == 1, "Equivalent favourite was duplicated"
        ui.capture("favorite-one-group-plus-live")
        open_alias()
        ui.tap("Remove from liked")
        open_likes()
        assert exact_favorite_count() == 0, "Favourite returned after reopening"
        ui.capture("favorite-removed-live-kept")
        open_alias()
        ui.tap("Add to liked")
        open_likes()
        assert exact_favorite_count() == 1, "Favourite was not restored once"
        ui.capture("favorite-restored-once")
        return "UI exercised persisted synthetic groups and preserved the live edition; catalogue discovery is a separate check"

    def search_album(query, title):
        ui.launch()
        ui.tap("Search")
        for _ in range(4):
            editable = [node for node in ui.layout().iter("node") if node.get("class") == "android.widget.EditText"]
            if editable:
                break
            time.sleep(1)
        assert editable, "Global search field unavailable"
        tap_node(editable[0])
        ui.adb("shell", "input", "text", query)
        ui.adb("shell", "input", "keyevent", "KEYCODE_ENTER")
        try:
            ui.tap("Albums")
        except AssertionError:
            pass
        ui.tap(title, swipe=True)

    def search_data():
        search_album("Tainy%sDATA", "DATA")
        ui.wait_for("obstáculo", "PASIEMPRE", "Listen", swipe=True)
        ui.capture("data-album-header")

    def revision_audio_and_profiles():
        def play_from_likes(title):
            library()
            ui.tap("Liked", "Liked songs", swipe=True)
            ui.tap(title, swipe=True)
            ui.song_played(title, "local-played-" + title.replace(" ", "-"))
            ui.adb("shell", "input", "keyevent", "KEYCODE_MEDIA_PLAY")
            tree, _ = ui.wait_for(title)
            labels = ui.matched(tree, (title,))
            tap_node(max(labels, key=lambda node: center(node)[1]))
            ui.tap(title)
            ui.wait_for("About song")

        lead = ("Go to Alvaro Diaz’s profile", "Go to Álvaro Díaz’s profile")
        guest = "Go to Tainy’s profile"
        play_from_likes("QA Reference Tone")
        ui.wait_for(*lead)
        time.sleep(3)
        ui.wait_for(*lead)
        ui.capture("single-performer-after-load")
        ui.tap(*lead)
        ui.wait_for("Álvaro Díaz", "Alvaro Diaz")
        ui.capture("single-performer-profile")

        play_from_likes("QA Reference Tone")
        ui.adb("shell", "input", "keyevent", "KEYCODE_MEDIA_PLAY")
        ui.tap("View album")
        ui.wait_for("OPUS Revision QA Album")
        _, row = ui.wait_for("QA Reference Tone")
        (ui.EVIDENCE / "alias-row-bounds.json").write_text(json.dumps(ui.bounds(row)))
        ui.capture("alias-album-playing")
        ui.adb("shell", "input", "keyevent", "KEYCODE_MEDIA_PAUSE")
        time.sleep(1)
        ui.capture("alias-album-paused")
        ui.adb("shell", "input", "keyevent", "KEYCODE_MEDIA_PLAY")
        time.sleep(1)
        ui.capture("alias-album-resumed")
        ui.song_played("QA Reference Tone", "alias-album-resumed-audio")

        play_from_likes("QA Duo Tone")
        def credit_rows():
            tree, _ = ui.wait_for(*lead)
            rows = ui.matched(tree, (*lead, guest))
            assert len(rows) == 2
            return [node.get("text") for node in sorted(rows, key=lambda node: center(node)[1])]

        initial_credits = credit_rows()
        time.sleep(3)
        final_credits = credit_rows()
        assert initial_credits == final_credits
        (ui.EVIDENCE / "local-credit-order.json").write_text(json.dumps(final_credits, ensure_ascii=False))
        ui.capture("multiple-performers-after-load")
        ui.tap(guest)
        ui.wait_for("Tainy")
        ui.capture("collaborator-profile")
        return "Local audio advanced through the navigation; captured the equivalent row and stable artist links"

    def revision_header_scroll():
        for theme in ("yes", "no"):
            ui.adb("shell", "cmd", "uimode", "night", theme)
            for label, query, title in (
                ("debi", "Bad%sBunny%sDebi%sTirar%sMas%sFotos", "DeBÍ TiRAR MáS FOToS"),
                ("data", "Tainy%sDATA", "DATA"),
            ):
                search_album(query, title)
                ui.capture(f"{label}-{theme}-expanded")
                recording_path = "/sdcard/opus-header-scroll.mp4"
                recording = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", "12", recording_path])
                try:
                    time.sleep(0.8)
                    for index, duration in enumerate((720, 720, 200)):
                        ui.adb("shell", "input", "swipe", "400", "725", "400", "575", str(duration))
                        (ui.EVIDENCE / f"{label}-{theme}-scroll-{index}.png").write_bytes(ui.adb("exec-out", "screencap", "-p"))
                    ui.adb("shell", "input", "swipe", "400", "450", "400", "950", "210")
                finally:
                    recording.wait(timeout=20)
                    ui.adb("pull", recording_path, str(ui.EVIDENCE / f"{label}-{theme}-scroll.mp4"))
        return "Recorded slow scroll, quick scroll and rest in both themes for visual review"

    def collect_credits():
        search_data()
        cases = (
            ("pasiempre", ("Tainy", "Arcángel", "Myke Towers", "JHAYCO", "Omar Courtz", "Arca")),
            ("colmillo", ("Tainy", "J Balvin", "Young Miko", "Jowell", "Randy")),
            ("la baby", ("Tainy", "Daddy Yankee", "Feid", "Sech")),
        )
        visible = {}
        for track, expected in cases:
            for _ in range(8):
                tree = ui.layout()
                rows = [node for node in tree.iter("node")
                        if any(title.casefold().split(" (")[0] == track
                               for title in (node.get("text", ""), node.get("content-desc", "")))]
                if rows:
                    row = rows[0]
                    parent = {child: node for node in tree.iter("node") for child in node}
                    children = parent.get(row, row)
                    texts = [node.get("text", "") for node in children.iter("node") if node is not row]
                    raw = " ".join(text for text in texts if text and not text.casefold().startswith(track))
                    visible[track] = raw
                    ui.capture("credit-" + track.replace(" ", "-"))
                    break
                ui.swipe_up()
            else:
                raise AssertionError(f"Track not found in DATA: {track}")
        (ui.EVIDENCE / "visible-credits.json").write_text(json.dumps(visible, ensure_ascii=False, indent=2))
        for track, expected in cases:
            for name in expected:
                assert re.search(r"\b" + re.escape(name) + r"\b", visible[track], re.I), (track, name, visible[track])
        return "Visible artist credits checked against the catalogue reference; persistence requires separate review"

    def album_and_ep():
        search_data()
        ui.clear_album_trace()
        ui.tap("obstáculo", swipe=True)
        try:
            ui.song_played("obstáculo", "data-obstaculo", edition=True)
        finally:
            (ui.EVIDENCE / "data-obstaculo-provider.txt").write_bytes(ui.adb("logcat", "-d", "-s", "AlbumAudio:D"))

    def playlist_and_album():
        library()
        ui.tap("Playlists", swipe=True)
        ui.tap("OPUS 1.3.1 QA", swipe=True)
        ui.tap("MALASNOTICIAS.", swipe=True)
        ui.song_played("MALASNOTICIAS.", "playlist-malasnoticias")
        ui.launch("browse/" + ui.OMAKASE)
        ui.wait_for("OMAKASE")
        ui.clear_album_trace()
        ui.tap("MALASNOTICIAS.", swipe=True)
        ui.song_played("MALASNOTICIAS.", "album-malasnoticias", edition=True)

    def playback_indicator():
        search_data()
        ui.wait_for("obstáculo", swipe=True)
        record_path = "/sdcard/opus-141-indicator.mp4"
        recording = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", "32", record_path])
        try:
            ui.tap("obstáculo", swipe=True)
            ui.song_played("obstáculo", "indicator-pause", edition=True)
            ui.adb("shell", "input", "keyevent", "KEYCODE_MEDIA_PLAY")
            ui.song_played("obstáculo", "indicator-resume", edition=True)
        finally:
            try:
                recording.wait(timeout=34)
            except subprocess.TimeoutExpired:
                recording.kill()
                recording.wait()
            ui.adb("pull", record_path, str(ui.EVIDENCE / "indicator.mp4"), timeout=25)
        return "Media session confirmed playback, pause and resumption; inspect recording for animation and scroll"

    def capsules():
        for theme in ("yes", "no"):
            ui.adb("shell", "cmd", "uimode", "night", theme)
            library()
            ui.tap("Liked", "Liked songs", swipe=True)
            ui.swipe_up()
            ui.capture(f"liked-capsule-{theme}")
            library()
            ui.tap("Playlists", swipe=True)
            ui.tap("OPUS 1.3.1 QA", swipe=True)
            ui.swipe_up()
            ui.capture(f"playlist-capsule-{theme}")
            ui.launch("browse/" + ui.OMAKASE)
            ui.wait_for("OMAKASE")
            ui.swipe_up()
            ui.capture(f"album-capsule-{theme}")
        return "Review screenshots in both themes"

    tests = (("A14 clean default blur", blur),) if mode == "clean" else (
        ("A14-A15 blur reset and preserved preference", blur),
        ("A11-A13 collection controls", search_controls),
        ("A01-A05 synthetic recordings", favorite_group),
        ("A06 DATA album playback", album_and_ep),
        ("A06 EP playback", ui.canonical_ep),
        ("A06 album vs playlist playback", playlist_and_album),
        ("A07 DATA visible credits", collect_credits),
        ("A09-A10 headers and capsules", capsules),
        ("A16-A17 playback indicator", playback_indicator),
    )
    if mode == "remaining":
        tests = (("A01-A05 synthetic recordings", favorite_group),)
    if mode == "revision-details":
        tests = (("T01-T02 T10-T15 local audio and song details", revision_audio_and_profiles),)
    elif mode == "revision":
        tests = (
            ("T01-T02 T10-T15 local audio and song details", revision_audio_and_profiles),
            ("T17-T18 album header scroll", revision_header_scroll),
            *tests,
        )
    results = {}
    try:
        for name, test in tests:
            try:
                detail = test()
                results[name] = {"status": "evidence" if detail else "pass", "detail": detail}
            except (AssertionError, IndexError, StopIteration, subprocess.SubprocessError, ET.ParseError) as error:
                results[name] = {"status": "blocked", "detail": str(error)}
                try:
                    ui.capture("blocked-" + name.replace(" ", "-"))
                except subprocess.SubprocessError:
                    pass
            print(name, results[name], flush=True)
    finally:
        Path(evidence, "results.json").write_text(json.dumps(results, indent=2, ensure_ascii=False) + "\n")
        ui.adb("shell", "cmd", "uimode", "night", "auto")
    assert all(result["status"] != "blocked" for result in results.values()), "One or more Android checks are blocked"


if __name__ == "__main__":
    action, *arguments = sys.argv[1:]
    {"preference": preference, "verify": verify_database, "fixture": seed_recordings,
     "revision-audio": seed_revision_audio, "revision-inventory": revision_inventory, "screen": screen}[action](*arguments)
