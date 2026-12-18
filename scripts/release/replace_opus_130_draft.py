#!/usr/bin/env python3
"""Replace the four verified assets of the existing OPUS 1.3.0 draft."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

REPO = "josiwav/OPUS"
VERSION = "1.3.0"
CODE = 1016
TAG = f"opus-v{VERSION}"
DRAFT_ID = 488409960
DRAFT = f"repos/{REPO}/releases/{DRAFT_ID}"
LEDGER = f"<!-- opus-version-code: {CODE} -->"
BASE = "633144bacf73df3e0b5dbe3a0eed68813c5e0f42"
ORIGINAL = {
    "OPUS-1.3.0-arm64-foss.apk": 902777702,
    "OPUS-1.3.0-universal-foss.apk": 902777701,
    "opus-update.json": 902777704,
    "SHA256SUMS": 902777710,
}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def api(endpoint, method="GET", data=None, file=None):
    command = ["gh", "api", "--method", method, endpoint]
    if file:
        command += ["--header", "Content-Type: application/octet-stream", "--input", str(file)]
    if data is not None:
        command += ["--input", "-"]
    output = subprocess.check_output(command, input=json.dumps(data) if data is not None else None, text=True)
    return json.loads(output) if output.strip() else None


def ensure_no_tag():
    tags = subprocess.check_output(
        ["git", "ls-remote", "--tags", f"https://github.com/{REPO}.git", f"refs/tags/{TAG}"], text=True
    )
    require(not tags, f"The Git tag {TAG} already exists")


def draft():
    release = api(DRAFT)
    require(
        release["id"] == DRAFT_ID and release["draft"] is True and release["published_at"] is None
        and release["prerelease"] is False and release["tag_name"] == TAG
        and release["name"] == f"OPUS {VERSION}" and (release["body"] or "").splitlines().count(LEDGER) == 1,
        "The requested release is no longer the same unpublished 1.3.0 draft",
    )
    return release


def assets(release):
    return {asset["name"]: asset for asset in release["assets"]}


def check_baseline():
    ensure_no_tag()
    original = draft()
    require(original["target_commitish"] == BASE, "Existing draft points to an unexpected commit")
    require({name: asset["id"] for name, asset in assets(original).items()} == ORIGINAL,
            "Existing draft assets changed since the backup")
    return original


def verify_sequence():
    output = subprocess.check_output(
        ["gh", "api", "--paginate", f"repos/{REPO}/releases?per_page=100"], text=True
    )
    remaining = output.lstrip()
    while remaining:
        page, offset = json.JSONDecoder().raw_decode(remaining)
        remaining = remaining[offset:].lstrip()
        for release in page:
            if release["id"] == DRAFT_ID or not release["tag_name"].startswith("opus-v"):
                continue
            markers = re.findall(r"^<!-- opus-version-code: ([1-9][0-9]*) -->\r?$", release["body"] or "", re.M)
            require(release["tag_name"] != TAG and len(markers) == 1 and int(markers[0]) < CODE,
                    f"Conflicting release or missing version ledger marker: {release['tag_name']}")


def verify_artifact(directory, commit, fingerprint):
    require(re.fullmatch(r"[a-f0-9]{40}", commit) and commit != BASE, "Invalid new commit")
    require(re.fullmatch(r"[a-f0-9]{64}", fingerprint), "Invalid certificate fingerprint")
    notes = (directory / "NOTES.md").read_text()
    require(notes.splitlines().count(LEDGER) == 1, "Missing 1.3.0 ledger marker in the notes")
    files = {}
    for name in ORIGINAL:
        path = directory / name
        with path.open("rb") as stream:
            files[name] = (path.stat().st_size, hashlib.file_digest(stream, "sha256").hexdigest())
    expected_checksums = "".join(f"{digest}  {name}\n" for name, (_, digest) in files.items() if name != "SHA256SUMS")
    require((directory / "SHA256SUMS").read_text() == expected_checksums, "Unexpected checksums")
    manifest = json.loads((directory / "opus-update.json").read_text())
    require(
        all(manifest.get(key) == value for key, value in
            dict(schema=1, tag=TAG, version=VERSION, versionCode=CODE, channel="stable", commit=commit).items()),
        "Manifest does not describe the signed 1.3.0 build",
    )
    apks = manifest["apks"]
    require(len(apks) == 2 and {apk["name"] for apk in apks} == {name for name in ORIGINAL if name.endswith(".apk")},
            "The ARM64 and Universal packages must both appear in the manifest")
    for apk in apks:
        require((apk["size"], apk["sha256"]) == files[apk["name"]]
                and apk["certificateSha256"] == fingerprint and apk["applicationId"] == "app.opus.music",
                f"Unexpected manifest identity or integrity value for {apk['name']}")
    return files, notes


def verify_asset(asset, file_identity):
    size, digest = file_identity
    require(asset["state"] == "uploaded" and asset["size"] == size and asset["digest"] == f"sha256:{digest}",
            f"GitHub did not confirm the complete asset {asset['name']}")


def rename(asset_id, name):
    api(f"repos/{REPO}/releases/assets/{asset_id}", "PATCH", {"name": name})


def delete(asset_id):
    api(f"repos/{REPO}/releases/assets/{asset_id}", "DELETE")


def update_draft(commit, notes):
    api(DRAFT, "PATCH", dict(tag_name=TAG, target_commitish=commit, body=notes, draft=True, prerelease=False))


def replace(directory, commit, fingerprint, attempt):
    baseline = check_baseline()
    verify_sequence()
    files, notes = verify_artifact(directory, commit, fingerprint)
    require(re.fullmatch(r"[0-9]+-[0-9]+", attempt), "Invalid Actions run or attempt")
    staged_names = {name: f"new-{attempt}-{name}" for name in ORIGINAL}
    backup_names = {name: f"old-{attempt}-{name}" for name in ORIGINAL}
    staged_ids = {}

    try:
        for name, staged in staged_names.items():
            asset = api(f"https://uploads.github.com/{DRAFT}/assets?name={staged}", "POST", file=directory / name)
            staged_ids[name] = asset["id"]
            verify_asset(asset, files[name])

        current = draft()
        remote = assets(current)
        require(current["target_commitish"] == BASE and current["body"] == baseline["body"]
                and set(remote) == set(ORIGINAL) | set(staged_names.values())
                and all(remote[name]["id"] == asset_id for name, asset_id in ORIGINAL.items()),
                "Draft changed while staging the new assets")
        for name, staged in staged_names.items():
            require(remote[staged]["id"] == staged_ids[name], f"Staged asset changed: {name}")
            verify_asset(remote[staged], files[name])
        ensure_no_tag()

        for name, asset_id in ORIGINAL.items():
            rename(asset_id, backup_names[name])
        for name, asset_id in staged_ids.items():
            rename(asset_id, name)
        before_update = draft()
        require(before_update["target_commitish"] == BASE and before_update["body"] == baseline["body"],
                "Draft moved concurrently during promotion")
        update_draft(commit, notes)

        final = draft()
        remote = assets(final)
        require(final["target_commitish"] == commit and final["body"] == notes
                and set(remote) == set(ORIGINAL) | set(backup_names.values()),
                "Draft changed while promoting the verified assets")
        for name, asset_id in staged_ids.items():
            require(remote[name]["id"] == asset_id and remote[backup_names[name]]["id"] == ORIGINAL[name],
                    f"Asset IDs changed during promotion: {name}")
            verify_asset(remote[name], files[name])
        ensure_no_tag()
    except Exception:
        # Re-read remote state because the connection could have failed after a successful write.
        current = draft()
        require(current["target_commitish"] in (BASE, commit), "Draft moved concurrently. Backups retained")
        for name, asset in assets(current).items():
            if name in staged_names.values() or asset["id"] in staged_ids.values():
                delete(asset["id"])
        for name, asset in assets(draft()).items():
            if name in backup_names.values():
                original_name = next(original for original, backup in backup_names.items() if backup == name)
                require(asset["id"] == ORIGINAL[original_name], "Unexpected backup asset. Backups retained")
                rename(asset["id"], original_name)
        current = draft()
        if current["target_commitish"] == commit:
            update_draft(BASE, baseline["body"] if current["body"] == notes else current["body"])
        check_baseline()
        raise

    # Once the replacement is complete, a failed backup cleanup must never roll it back.
    for asset_id in ORIGINAL.values():
        delete(asset_id)
    final = draft()
    require(final["target_commitish"] == commit and set(assets(final)) == set(ORIGINAL),
            "Draft cleanup did not leave exactly the four canonical assets")
    for name, asset in assets(final).items():
        require(asset["id"] == staged_ids[name], f"Unexpected final asset ID for {name}")
        verify_asset(asset, files[name])
        print(f"{asset['id']}  {asset['digest']}  {name}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--replace", type=Path)
    args = parser.parse_args()
    require(os.environ["GITHUB_REPOSITORY"] == REPO and os.environ["GITHUB_REF"] == "refs/heads/main",
            "Run only on the official main branch")
    require(os.environ["OPUS_VERSION"] == VERSION and os.environ["OPUS_CODE"] == str(CODE),
            "Only the existing 1.3.0 draft can be replaced")
    if args.replace is None:
        check_baseline()
        verify_sequence()
    else:
        replace(args.replace, os.environ["GITHUB_SHA"], os.environ["CERTIFICATE"].replace(":", "").lower(),
                f"{os.environ['GITHUB_RUN_ID']}-{os.environ['GITHUB_RUN_ATTEMPT']}")


if __name__ == "__main__":
    main()
