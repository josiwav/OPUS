#!/usr/bin/env python3
"""Replace the four assets of a pinned OPUS revision while leaving the published release metadata untouched."""

import argparse
from dataclasses import dataclass
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

from replace_opus_130_draft import api, assets, delete, rename, require, verify_asset


REPO = "josiwav/OPUS"
MANIFEST = "opus-update.json"
SUMS = "SHA256SUMS"
FINGERPRINT = "f8372032cc26672be4e826708cecc1b3d9a07463bcbb06b6ec386f391bc9b377"


@dataclass(frozen=True)
class PublishedRevision:
    version: str
    release_id: int
    tag_sha: str
    notes_sha: str
    published_at: str
    base_code: int
    next_code: int
    original: dict[str, tuple[int, str]]

    @property
    def tag(self):
        return f"opus-v{self.version}"

    @property
    def endpoint(self):
        return f"repos/{REPO}/releases/{self.release_id}"

    @property
    def apk_abis(self):
        return {
            f"OPUS-{self.version}-arm64-foss.apk": {"arm64-v8a"},
            f"OPUS-{self.version}-universal-foss.apk": {"arm64-v8a", "armeabi-v7a", "x86", "x86_64"},
        }

    @property
    def promotion_order(self):
        return (*self.apk_abis, SUMS, MANIFEST)


REVISION_140 = PublishedRevision(
    version="1.4.0",
    release_id=490674390,
    tag_sha="f12bd8cd4978710ec95f79ec87ff9bd855d509df",
    notes_sha="dfc823c23036ee172f09c1a62f1a43a9aa8dcae558c06667cff2cba9a00831ba",
    published_at="2026-12-21T15:36:10Z",
    base_code=1020,
    next_code=1021,
    original={
        "opus-update.json": (918145365, "eb49271dde75d561da71c483ede36fd41645b1c3daa0b639465e4db4265378b6"),
        "OPUS-1.4.0-arm64-foss.apk": (918145435, "f221c3009b9c8ba7682ffbeb324236853b7dca7e64d3dbb084893adb3285faac"),
        "OPUS-1.4.0-universal-foss.apk": (918145660, "68596ff68fb5b1e09cd8c2a66dd23b35fbd23a0a6380cf3add2969f9490bf70f"),
        "SHA256SUMS": (918145915, "b27768d4730bc89e890c654355ba69fb0247ea44c42f65ba8dcca9944150748e"),
    },
)

REVISION_141 = PublishedRevision(
    version="1.4.1",
    release_id=492269996,
    tag_sha="97527b8e734c92904c8a5946a2883019b57981f1",
    notes_sha="fa463dbda4d6ccd062189abd751a5350169612fb26593ca329e9bd5c022439bc",
    published_at="2026-12-22T04:49:30Z",
    base_code=1022,
    next_code=1023,
    original={
        'OPUS-1.4.1-arm64-foss.apk': (919609525, '2a7f66babf079b10e35a7a0838b923a569238be61451b8b059869c06c88f845f'),
        'OPUS-1.4.1-universal-foss.apk': (919609529, '66b3f6c687aca9bfc3fb56dadc2495b8a2f6fa7410e5f5bf4d905c52ebdc07f9'),
        'opus-update.json': (919609527, '688440c684075cef67eee80234c9f5ece58e352b19ac75561319ba576e6bbed2'),
        'SHA256SUMS': (919609526, 'c4b71a23befa3bc4c2ef47ad69dcaff0d0de2a9a6958492bedeee65b3124ab93'),
    },
)


def validate_sequence_tag(revision):
    tip = subprocess.check_output([
        "git", "ls-remote", "--tags", f"https://github.com/{REPO}.git", f"refs/tags/{revision.tag}",
    ], text=True).strip().split()
    require(tip == [revision.tag_sha, f"refs/tags/{revision.tag}"], "The published tag has changed")
    require(api(f"repos/{REPO}/releases/latest")["id"] == revision.release_id, f"Release {revision.release_id} is no longer Latest")


def read_release(revision):
    release = api(revision.endpoint)
    require(release["id"] == revision.release_id and release["tag_name"] == revision.tag and release["target_commitish"] == revision.tag_sha
            and release["name"] == f"OPUS {revision.version}" and not release["draft"] and not release["prerelease"]
            and release["published_at"] == revision.published_at and not release.get("immutable")
            and hashlib.sha256(release["body"].encode()).hexdigest() == revision.notes_sha,
            "The published release metadata or original notes changed")
    return release


def check_original(revision, release, staged=()):
    remote = assets(release)
    require(set(remote) == set(revision.original) | set(staged), "The published assets changed")
    for name, (asset_id, digest) in revision.original.items():
        item = remote[name]
        require(item["id"] == asset_id and item["digest"] == f"sha256:{digest}" and item["state"] == "uploaded",
                f"Original asset changed: {name}")


def published_version_code(release, revision=REVISION_140):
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
    require(manifest["schema"] == 1 and manifest["tag"] == revision.tag and manifest["version"] == revision.version
            and manifest["channel"] == "stable" and type(manifest["versionCode"]) is int
            and revision.base_code <= manifest["versionCode"] <= 2_100_000_000
            and re.fullmatch(r"[0-9a-f]{40}", manifest["commit"]), "Invalid published version ledger manifest")
    remote = assets(release)
    require({apk["name"] for apk in manifest["apks"]} == set(revision.apk_abis), "Published APK list changed")
    for apk in manifest["apks"]:
        require(apk["applicationId"] == "app.opus.music" and apk["distribution"] == "foss"
                and apk["certificateSha256"] == FINGERPRINT, "Published APK identity changed")
        verify_asset(remote[apk["name"]], (apk["size"], apk["sha256"]))
    return manifest["versionCode"]


def verify_candidate(revision, folder, commit):
    require(re.fullmatch(r"[0-9a-f]{40}", commit) and commit != revision.tag_sha, "Unexpected source commit")
    require({path.name for path in folder.iterdir()} == set(revision.original), "Expected only the four signed release files")
    identities = {}
    for name in revision.original:
        path = folder / name
        with path.open("rb") as stream:
            identities[name] = (path.stat().st_size, hashlib.file_digest(stream, "sha256").hexdigest())
    expected_sums = "".join(f"{identities[name][1]}  {name}\n" for name in (*revision.apk_abis, MANIFEST))
    require((folder / SUMS).read_text() == expected_sums, "The signed checksums differ from the files")
    manifest = json.loads((folder / MANIFEST).read_text())
    expected = dict(schema=1, tag=revision.tag, version=revision.version, versionCode=revision.next_code, channel="stable", commit=commit)
    require(all(manifest.get(key) == value for key, value in expected.items()), "The manifest does not describe this build")
    abis = revision.apk_abis
    require(len(manifest["apks"]) == 2 and {apk["name"] for apk in manifest["apks"]} == set(abis), "Expected both APKs")
    for apk in manifest["apks"]:
        require(apk["applicationId"] == "app.opus.music" and apk["distribution"] == "foss"
                and apk["certificateSha256"] == FINGERPRINT and apk["minSdk"] == 24
                and set(apk["abis"]) == abis[apk["name"]]
                and identities[apk["name"]] == (apk["size"], apk["sha256"]), f"APK metadata differs: {apk['name']}")
    return identities


def replace(revision, folder):
    current = read_release(revision)
    identities = verify_candidate(revision, folder, os.environ.get("OPUS_SIGNED_SHA", os.environ["GITHUB_SHA"]))
    validate_sequence_tag(revision)
    check_original(revision, current)
    require(published_version_code(current, revision) == revision.base_code, "The installed update code has changed")
    attempt = f"{os.environ['GITHUB_RUN_ID']}-{os.environ['GITHUB_RUN_ATTEMPT']}"
    require(re.fullmatch(r"[0-9]+-[0-9]+", attempt), "Unexpected Actions execution identity")
    staged = {name: f"new-{attempt}-{name}" for name in revision.original}
    backups = {name: f"old-{attempt}-{name}" for name in revision.original}
    staged_ids = {}
    try:
        for name, temporary in staged.items():
            item = api(f"https://uploads.github.com/{revision.endpoint}/assets?name={temporary}", "POST", file=folder / name)
            staged_ids[name] = item["id"]
            verify_asset(item, identities[name])
        ready = read_release(revision)
        check_original(revision, ready, staged.values())
        for name, temporary in staged.items():
            verify_asset(assets(ready)[temporary], identities[name])
        validate_sequence_tag(revision)
        # Hide the old discovery manifest before any APK name changes. Promote its successor last.
        for name, (asset_id, _) in revision.original.items():
            rename(asset_id, backups[name])
        for name in revision.promotion_order:
            rename(staged_ids[name], name)
        final = read_release(revision)
        remote = assets(final)
        require(set(remote) == set(revision.original) | set(backups.values()), "Unexpected release files after promotion")
        for name in revision.original:
            require(remote[name]["id"] == staged_ids[name] and remote[backups[name]]["id"] == revision.original[name][0],
                    f"Asset identity changed: {name}")
            verify_asset(remote[name], identities[name])
        require(published_version_code(final, revision) == revision.next_code, "The update ledger did not advance")
    except Exception:
        remote = assets(read_release(revision))
        for item in remote.values():
            if item["name"] in staged.values() or item["id"] in staged_ids.values():
                delete(item["id"])
        remote = assets(read_release(revision))
        for name in revision.promotion_order:
            if backups[name] in remote:
                require(remote[backups[name]]["id"] == revision.original[name][0], "Unexpected backup, left untouched")
                rename(revision.original[name][0], name)
        check_original(revision, read_release(revision))
        raise

    for asset_id, _ in revision.original.values():
        delete(asset_id)
    final = read_release(revision)
    require(set(assets(final)) == set(revision.original), "Four verified files are live; backup cleanup is incomplete")
    require(published_version_code(final, revision) == revision.next_code, f"The public manifest does not advertise code {revision.next_code}")
    validate_sequence_tag(revision)
    print(final["html_url"])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--replace", type=Path)
    arguments = parser.parse_args()
    revision = {item.version: item for item in (REVISION_140, REVISION_141)}.get(os.environ.get("OPUS_VERSION"))
    require(os.environ["GITHUB_REPOSITORY"] == REPO and os.environ["GITHUB_REF"] == "refs/heads/main"
            and revision is not None and os.environ["OPUS_CODE"] == str(revision.next_code),
            "Only a pinned OPUS revision may replace the four public assets")
    if arguments.replace:
        replace(revision, arguments.replace)
    else:
        validate_sequence_tag(revision)
        current = read_release(revision)
        check_original(revision, current)
        require(published_version_code(current, revision) == revision.base_code,
                f"The current manifest must advertise code {revision.base_code}")
