"""Exercise the real Room database from a disposable Android test installation."""
import json
from pathlib import Path
import sqlite3
import sys

operation, database, fixture = sys.argv[1:4]
with sqlite3.connect(database) as db:
    if operation == "seed":
        sql = Path(fixture).read_text()
        db.executescript("\n".join(line for line in sql.splitlines() if not line.startswith(".")))
        db.execute("PRAGMA wal_checkpoint(TRUNCATE)").fetchall()
        db.execute("PRAGMA journal_mode=DELETE").fetchall()
    else:
        snapshot = {
            "schema": db.execute("PRAGMA user_version").fetchone()[0],
            "integrity": db.execute("PRAGMA integrity_check").fetchall(),
            "relations": db.execute("PRAGMA foreign_key_check").fetchall(),
            "playlist": db.execute("SELECT songId,position FROM playlist_song_map WHERE playlistId='PLqa131' ORDER BY position").fetchall(),
            "favorites": db.execute("SELECT id,liked,likedDate FROM song WHERE liked ORDER BY id").fetchall(),
            "history": db.execute("SELECT songId,timestamp,playTime FROM event ORDER BY songId,timestamp").fetchall(),
            "credits": db.execute("""
                SELECT m.songId, a.name, a.id FROM song_artist_map m JOIN artist a ON a.id = m.artistId
                WHERE m.songId IN ('euurUq0YNbk', '5GAjsDoTkZs') ORDER BY m.songId, m.position
            """).fetchall(),
            "manualCredits": db.execute("SELECT songId,artists FROM song_edit WHERE songId='OPUS13qa000'").fetchall(),
        }
        assert snapshot["integrity"] == [("ok",)] and not snapshot["relations"]
        assert len(snapshot["playlist"]) == 3 and len(snapshot["favorites"]) >= 2 and snapshot["manualCredits"]
        print(json.dumps(snapshot, ensure_ascii=False, indent=2))
