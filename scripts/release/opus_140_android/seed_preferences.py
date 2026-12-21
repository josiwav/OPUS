"""Preferences for the disposable Android upgrade fixture."""
from pathlib import Path
from sys import argv

folder = Path(argv[1])
folder.mkdir(parents=True, exist_ok=True)


def varint(value):
    data = bytearray()
    while value > 127:
        data.append((value & 127) | 128)
        value >>= 7
    data.append(value)
    return bytes(data)


def bytes_field(index, value):
    return varint(index * 8 + 2) + varint(len(value)) + value


def entry(key, value):
    return bytes_field(1, bytes_field(1, key.encode()) + bytes_field(2, value))


prefs = b"".join((
    entry("setupCompleted", b"\x08\x01"),
    entry("setupLanguageConfirmed", b"\x08\x01"),
    entry("appTermsAccepted", b"\x18\x01"),
    entry("persistentQueue", b"\x08\x01"),
))
(folder / "settings.preferences_pb").write_bytes(prefs)
(folder / "setup_wizard_completed").touch()
(folder / "opus_interface_mode.xml").write_text('<?xml version="1.0" encoding="utf-8"?><map><boolean name="vintage" value="false" /></map>')
(folder / "podium_guide.xml").write_text('<?xml version="1.0" encoding="utf-8"?><map><int name="version" value="2" /><boolean name="seen" value="true" /><string name="result">skipped</string></map>')
