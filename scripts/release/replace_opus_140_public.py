#!/usr/bin/env python3
"""Replace the four 1.4.0 assets while leaving the published release metadata untouched."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

from replace_opus_130_draft import api, assets, delete, rename, require, verify_asset


REPO = "josiwav/OPUS"
RELEASE_ID = 490674390
RELEASE = f"repos/{REPO}/releases/{RELEASE_ID}"
TAG = "opus-v1.4.0"
TAG_SHA = "f12bd8cd4978710ec95f79ec87ff9bd855d509df"
NOTES_SHA = "dfc823c23036ee172f09c1a62f1a43a9aa8dcae558c06667cff2cba9a00831ba"
BASE_CODE = 1019
NEXT_CODE = 1020
MANIFEST = "opus-update.json"
SUMS = "SHA256SUMS"
ARM = "OPUS-1.4.0-arm64-foss.apk"
UNIVERSAL = "OPUS-1.4.0-universal-foss.apk"
ORIGINAL = {
    MANIFEST: (916537850, "10acc77542e79d658cdfbf23ac48f4603e674f625dc95f648258206b792bd6bc"),
    ARM: (916537454, "4ab33d77ca86173712dd32d3190592fa3a313d73a0446d36b9279668db053290"),
    UNIVERSAL: (916537631, "920ac4d862c7a4f2e625c9fc0b921daddd1f5e46855ac0e61c21484a39583d5e"),
    SUMS: (916537998, "249fd96052e7d650c68a2b33653ededddbada4e157fc9dedb786dcbaeaf0441d"),
}
PROMOTION_ORDER = (ARM, UNIVERSAL, SUMS, MANIFEST)
FINGERPRINT = "f8372032cc26672be4e826708cecc1b3d9a07463bcbb06b6ec386f391bc9b377"


def validate_sequence_tag():
    tip = subprocess.check_output([
        "git", "ls-remote", "--tags", f"https://github.com/{REPO}.git", f"refs/tags/{TAG}",
    ], text=True).strip().split()
    require(tip == [TAG_SHA, f"refs/tags/{TAG}"], "The published tag has changed")
    require(api(f"repos/{REPO}/releases/latest")["id"] == RELEASE_ID, "Release 490674390 is no longer Latest")


def read_release():
    release = api(RELEASE)
    require(release["id"] == RELEASE_ID and release["tag_name"] == TAG and release["target_commitish"] == TAG_SHA
            and release["name"] == "OPUS 1.4.0" and not release["draft"] and not release["prerelease"]
            and release["published_at"] == "2026-12-21T15:36:10Z" and not release.get("immutable")
            and hashlib.sha256(release["body"].encode()).hexdigest() == NOTES_SHA,
            "The published release metadata or original notes changed")
    return release


def check_original(release, staged=()):
    remote = assets(release)
    require(set(remote) == set(ORIGINAL) | set(staged), "The published assets changed")
    for name, (asset_id, digest) in ORIGINAL.items():
        item = remote[name]
        require(item["id"] == asset_id and item["digest"] == f"sha256:{digest}" and item["state"] == "uploaded",
                f"Original asset changed: {name}")


def published_version_code(release):
    """The verified manifest records the current APK code even when the notes are frozen."""
    asset = assets(release).get(MANIFEST)
    require(asset is not None and asset["state"] == "uploaded" and 0 < asset["size"] <= 65536,
            "The current release manifest is unavailable")
    raw = subprocess.check_output([
        "gh", "api", "-H", "Accept: application/octet-stream", f"repos/{REPO}/releases/assets/{asset['id']}",
    ], timeout=30)
    require(len(raw) == asset["size"] and f"sha256:{hashlib.sha256(raw).hexdigest()}" == asset["digest"],
            "The published manifest did not match the release digest")
    manifest = json.loads(raw)
    require(manifest["schema"] == 1 and manifest["tag"] == TAG and manifest["version"] == "1.4.0"
            and manifest["channel"] == "stable" and type(manifest["versionCode"]) is int
            and BASE_CODE <= manifest["versionCode"] <= 2_100_000_000
            and re.fullmatch(r"[0-9a-f]{40}", manifest["commit"]), "Invalid published version ledger manifest")
    remote = assets(release)
    require({apk["name"] for apk in manifest["apks"]} == {ARM, UNIVERSAL}, "Published APK list changed")
    for apk in manifest["apks"]:
        require(apk["applicationId"] == "app.opus.music" and apk["distribution"] == "foss"
                and apk["certificateSha256"] == FINGERPRINT, "Published APK identity changed")
        verify_asset(remote[apk["name"]], (apk["size"], apk["sha256"]))
    return manifest["versionCode"]


def verify_candidate(folder, commit):
    require(re.fullmatch(r"[0-9a-f]{40}", commit) and commit != TAG_SHA, "Unexpected source commit")
    require({path.name for path in folder.iterdir()} == set(ORIGINAL), "Expected only the four signed release files")
    identities = {}
    for name in ORIGINAL:
        path = folder / name
        with path.open("rb") as stream:
            identities[name] = (path.stat().st_size, hashlib.file_digest(stream, "sha256").hexdigest())
    expected_sums = "".join(f"{identities[name][1]}  {name}\n" for name in (ARM, UNIVERSAL, MANIFEST))
    require((folder / SUMS).read_text() == expected_sums, "The signed checksums differ from the files")
    manifest = json.loads((folder / MANIFEST).read_text())
    expected = dict(schema=1, tag=TAG, version="1.4.0", versionCode=NEXT_CODE, channel="stable", commit=commit)
    require(all(manifest.get(key) == value for key, value in expected.items()), "The manifest does not describe this build")
    abis = {ARM: {"arm64-v8a"}, UNIVERSAL: {"arm64-v8a", "armeabi-v7a", "x86", "x86_64"}}
    require(len(manifest["apks"]) == 2 and {apk["name"] for apk in manifest["apks"]} == set(abis), "Expected both APKs")
    for apk in manifest["apks"]:
        require(apk["applicationId"] == "app.opus.music" and apk["distribution"] == "foss"
                and apk["certificateSha256"] == FINGERPRINT and apk["minSdk"] == 24
                and set(apk["abis"]) == abis[apk["name"]]
                and identities[apk["name"]] == (apk["size"], apk["sha256"]), f"APK metadata differs: {apk['name']}")
    return identities


def replace(folder):
    current = read_release()
    identities = verify_candidate(folder, os.environ.get("OPUS_SIGNED_SHA", os.environ["GITHUB_SHA"]))
    validate_sequence_tag()
    check_original(current)
    require(published_version_code(current) == BASE_CODE, "The installed update code has changed")
    attempt = f"{os.environ['GITHUB_RUN_ID']}-{os.environ['GITHUB_RUN_ATTEMPT']}"
    require(re.fullmatch(r"[0-9]+-[0-9]+", attempt), "Unexpected Actions execution identity")
    staged = {name: f"new-{attempt}-{name}" for name in ORIGINAL}
    backups = {name: f"old-{attempt}-{name}" for name in ORIGINAL}
    staged_ids = {}
    try:
        for name, temporary in staged.items():
            item = api(f"https://uploads.github.com/{RELEASE}/assets?name={temporary}", "POST", file=folder / name)
            staged_ids[name] = item["id"]
            verify_asset(item, identities[name])
        ready = read_release()
        check_original(ready, staged.values())
        for name, temporary in staged.items():
            verify_asset(assets(ready)[temporary], identities[name])
        validate_sequence_tag()
        # Hide the old discovery manifest before any APK name changes. Promote its successor last.
        for name, (asset_id, _) in ORIGINAL.items():
            rename(asset_id, backups[name])
        for name in PROMOTION_ORDER:
            rename(staged_ids[name], name)
        final = read_release()
        remote = assets(final)
        require(set(remote) == set(ORIGINAL) | set(backups.values()), "Unexpected release files after promotion")
        for name in ORIGINAL:
            require(remote[name]["id"] == staged_ids[name] and remote[backups[name]]["id"] == ORIGINAL[name][0],
                    f"Asset identity changed: {name}")
            verify_asset(remote[name], identities[name])
        require(published_version_code(final) == NEXT_CODE, "The update ledger did not advance")
    except Exception:
        remote = assets(read_release())
        for item in remote.values():
            if item["name"] in staged.values() or item["id"] in staged_ids.values():
                delete(item["id"])
        remote = assets(read_release())
        for name in PROMOTION_ORDER:
            if backups[name] in remote:
                require(remote[backups[name]]["id"] == ORIGINAL[name][0], "Unexpected backup, left untouched")
                rename(ORIGINAL[name][0], name)
        check_original(read_release())
        raise

    for asset_id, _ in ORIGINAL.values():
        delete(asset_id)
    final = read_release()
    require(set(assets(final)) == set(ORIGINAL), "Four verified files are live; backup cleanup is incomplete")
    require(published_version_code(final) == NEXT_CODE, "The public manifest does not advertise code 1020")
    validate_sequence_tag()
    print(final["html_url"])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--replace", type=Path)
    arguments = parser.parse_args()
    require(os.environ["GITHUB_REPOSITORY"] == REPO and os.environ["GITHUB_REF"] == "refs/heads/main"
            and os.environ["OPUS_VERSION"] == "1.4.0" and os.environ["OPUS_CODE"] == str(NEXT_CODE),
            "Only OPUS 1.4.0 code 1020 may replace these four assets")
    if arguments.replace:
        replace(arguments.replace)
    else:
        validate_sequence_tag()
        current = read_release()
        check_original(current)
        require(published_version_code(current) == BASE_CODE, "The current manifest must advertise 1019")
