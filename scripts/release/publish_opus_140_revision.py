#!/usr/bin/env python3
"""Promote the already signed 1019 artifacts within OPUS 1.4.0 draft 490674390."""

import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys

from replace_opus_130_draft import api, assets, delete, rename, require, verify_asset


REPO = "josiwav/OPUS"
RELEASE = f"repos/{REPO}/releases/490674390"
TAG = "opus-v1.4.0"
DRAFT_PLACEHOLDER = "untagged-8f9ef572e7b84e68f300"
BASE = "e4a2e1a798ea2108b7ae97c99df7dffca5074639"
TARGET = "f12bd8cd4978710ec95f79ec87ff9bd855d509df"
BASE_NOTES = "c659962190cf7955f59a7f70cc77282a4ebe71d98a7f36a54b24ad5d1f9dfc22"
NOTES = "3641d44f6c4904df94250c24b949ffff13d842d6010937c42c218b212197205c"
ARM = "OPUS-1.4.0-arm64-foss.apk"
UNIVERSAL = "OPUS-1.4.0-universal-foss.apk"
MANIFEST = "opus-update.json"
SUMS = "SHA256SUMS"
BASELINE = {
    ARM: (913857308, "a03a96482bd886f7475485242aff088d83bd45d8e2d546fbe0a43d75adcaffbd"),
    UNIVERSAL: (913857307, "f63bbddb15b1065757d1470122af40128a866ef7b0a8be3cccd253f4c755fb92"),
    MANIFEST: (913857305, "245485469dbc2246754b1d9586a65de62411513a3c5b1b486c08e8c7e9feec18"),
    SUMS: (913857306, "99e872e53e5628c1405527d9848dca94ae9398e8a1770ee546c1a0e79c7e9594"),
}
CANDIDATE = {
    ARM: (58113743, "4ab33d77ca86173712dd32d3190592fa3a313d73a0446d36b9279668db053290"),
    UNIVERSAL: (82284626, "920ac4d862c7a4f2e625c9fc0b921daddd1f5e46855ac0e61c21484a39583d5e"),
    MANIFEST: (1030, "10acc77542e79d658cdfbf23ac48f4603e674f625dc95f648258206b792bd6bc"),
    SUMS: (271, "249fd96052e7d650c68a2b33653ededddbada4e157fc9dedb786dcbaeaf0441d"),
}
FINGERPRINT = "f8372032cc26672be4e826708cecc1b3d9a07463bcbb06b6ec386f391bc9b377"


def read_draft():
    release = api(RELEASE)
    tag_matches = release["tag_name"] == TAG or (
        release["tag_name"] == DRAFT_PLACEHOLDER and release["target_commitish"] == TARGET
    )
    require(release["id"] == 490674390 and release["draft"] and release["published_at"] is None
            and not release["prerelease"] and tag_matches
            and release["name"] == "OPUS 1.4.0", "The original 1.4.0 draft changed")
    return release


def verify_sequence():
    tags = subprocess.check_output([
        "git", "ls-remote", "--tags", f"https://github.com/{REPO}.git", f"refs/tags/{TAG}",
    ], text=True)
    require(not tags, f"The Git tag {TAG} already exists")
    require(api(f"repos/{REPO}/releases/latest")["tag_name"] == "opus-v1.3.1", "Latest release changed")
    pages = subprocess.check_output([
        "gh", "api", "--paginate", f"repos/{REPO}/releases?per_page=100",
    ], text=True).lstrip()
    while pages:
        page, end = json.JSONDecoder().raw_decode(pages)
        pages = pages[end:].lstrip()
        for release in page:
            if release["id"] == 490674390 or not release["tag_name"].startswith("opus-v"):
                continue
            markers = re.findall(r"^<!-- opus-version-code: ([1-9][0-9]*) -->\r?$", release["body"] or "", re.M)
            require(release["tag_name"] != TAG and len(markers) == 1 and int(markers[0]) < 1019,
                    f"Conflicting version ledger entry: {release['tag_name']}")


def verify_artifact(directory):
    for name, (size, digest) in CANDIDATE.items():
        path = directory / name
        with path.open("rb") as stream:
            require(path.stat().st_size == size and hashlib.file_digest(stream, "sha256").hexdigest() == digest,
                    f"The file differs from the verified signing artifact: {name}")
    expected_sums = "".join(f"{digest}  {name}\n" for name, (_, digest) in CANDIDATE.items() if name != SUMS)
    require((directory / SUMS).read_text() == expected_sums, "The signed checksums do not match")
    manifest = json.loads((directory / MANIFEST).read_text())
    identity = dict(schema=1, tag=TAG, version="1.4.0", versionCode=1019, channel="stable", commit=TARGET)
    require(all(manifest.get(key) == value for key, value in identity.items()), "Unexpected updater manifest")
    require({row["name"] for row in manifest["apks"]} == {ARM, UNIVERSAL}, "Missing manifest APK")
    for row in manifest["apks"]:
        require(row["applicationId"] == "app.opus.music" and row["distribution"] == "foss"
                and row["certificateSha256"] == FINGERPRINT
                and (row["size"], row["sha256"]) == CANDIDATE[row["name"]], "Manifest APK metadata changed")
    notes = (directory / "NOTES.md").read_text()
    require(hashlib.sha256(notes.encode()).hexdigest() == NOTES, "Bilingual release notes changed")
    return notes


def check_original(release, extra=()):
    remote = assets(release)
    require(release["target_commitish"] == BASE and hashlib.sha256(release["body"].encode()).hexdigest() == BASE_NOTES
            and set(remote) == set(BASELINE) | set(extra), "The draft differs from the backed-up original")
    for name, (asset_id, digest) in BASELINE.items():
        require(remote[name]["id"] == asset_id and remote[name]["state"] == "uploaded"
                and remote[name]["digest"] == f"sha256:{digest}", f"Original asset changed: {name}")


def check_candidate(release, notes, extra=()):
    remote = assets(release)
    require(release["target_commitish"] == TARGET and release["body"] == notes
            and set(remote) == set(CANDIDATE) | set(extra), "The draft does not match the signed revision")
    for name, identity in CANDIDATE.items():
        verify_asset(remote[name], identity)


def promote(directory, notes):
    original = read_draft()
    check_original(original)
    attempt = f"{os.environ['GITHUB_RUN_ID']}-{os.environ['GITHUB_RUN_ATTEMPT']}"
    require(re.fullmatch(r"[0-9]+-[0-9]+", attempt), "Unexpected Actions run identity")
    staged = {name: f"new-{attempt}-{name}" for name in CANDIDATE}
    backups = {name: f"old-{attempt}-{name}" for name in BASELINE}
    staged_ids = {}
    try:
        for name, temporary in staged.items():
            asset = api(f"https://uploads.github.com/{RELEASE}/assets?name={temporary}", "POST", file=directory / name)
            staged_ids[name] = asset["id"]
            verify_asset(asset, CANDIDATE[name])
        pending = read_draft()
        check_original(pending, staged.values())
        for name, temporary in staged.items():
            verify_asset(assets(pending)[temporary], CANDIDATE[name])
        verify_sequence()
        for name, (asset_id, _) in BASELINE.items():
            rename(asset_id, backups[name])
        for name, asset_id in staged_ids.items():
            rename(asset_id, name)
        before_update = read_draft()
        require(before_update["target_commitish"] == BASE and before_update["body"] == original["body"],
                "Draft metadata changed while promoting the verified files")
        api(RELEASE, "PATCH", {"tag_name": TAG, "target_commitish": TARGET, "body": notes, "draft": True})
        check_candidate(read_draft(), notes, backups.values())
    except Exception:
        # A request may have taken effect before its response reached the runner.
        current = read_draft()
        require(current["target_commitish"] in (BASE, TARGET) and current["body"] in (original["body"], notes),
                "Draft metadata changed concurrently. Staged files and backups retained")
        for name, asset in assets(current).items():
            if name in staged.values() or asset["id"] in staged_ids.values():
                delete(asset["id"])
        remote = assets(read_draft())
        for name, temporary in backups.items():
            if temporary in remote:
                require(remote[temporary]["id"] == BASELINE[name][0], "Unexpected backup asset")
                rename(remote[temporary]["id"], name)
        if current["target_commitish"] == TARGET:
            api(RELEASE, "PATCH", {"tag_name": TAG, "target_commitish": BASE, "body": original["body"], "draft": True})
        check_original(read_draft())
        raise


def publish(directory):
    require(os.environ["GITHUB_REPOSITORY"] == REPO and os.environ["GITHUB_REF"] == "refs/heads/main"
            and os.environ["RELEASE_SHA"] == TARGET, "Publication must run on the official main branch")
    notes = verify_artifact(directory)
    verify_sequence()
    draft = read_draft()
    if draft["target_commitish"] == BASE:
        promote(directory, notes)
        draft = read_draft()

    reserved = {}
    for name, asset in assets(draft).items():
        if name not in CANDIDATE:
            match = re.fullmatch(r"old-[0-9]+-[0-9]+-(.+)", name)
            require(match is not None and match[1] in BASELINE, f"Unexpected extra draft asset: {name}")
            asset_id, digest = BASELINE[match[1]]
            require(asset["id"] == asset_id and asset["digest"] == f"sha256:{digest}", "Draft backup changed")
            reserved[name] = asset_id
    check_candidate(draft, notes, reserved)
    for asset_id in reserved.values():
        delete(asset_id)
    check_candidate(read_draft(), notes)
    verify_sequence()
    final = api(RELEASE, "PATCH", {
        "tag_name": TAG, "target_commitish": TARGET, "draft": False, "prerelease": False, "make_latest": "true",
    })
    require(final["id"] == 490674390 and final["tag_name"] == TAG and not final["draft"]
            and not final["prerelease"], "Expected a published stable release with the official tag")
    check_candidate(final, notes)
    require(api(f"repos/{REPO}/releases/latest")["id"] == 490674390, "Published release is not Latest")
    print(final["html_url"])


if __name__ == "__main__":
    publish(Path(sys.argv[1]))
