#!/usr/bin/env bash
set -euo pipefail

test "$GITHUB_REPOSITORY" = josiwav/OPUS
test "$GITHUB_REF" = refs/heads/main
signed_sha=b5a26ce3c1b8c58341e090b0d3834df632c1f6e1
artifact_id=17496020984
digest=0302e83a8024cdd9a01dda19f3cd52a4769023b84376dbaa9637c6664ea06832
run="repos/$GITHUB_REPOSITORY/actions/runs/50930032364"
git merge-base --is-ancestor "$signed_sha" "$GITHUB_SHA"
# Permit changes to QA and release tooling while testing the already signed build.
while IFS= read -r path; do
    case "$path" in
        .github/workflows/opus-official-release.yml | scripts/release/fetch_opus_140_1021.sh | \
        scripts/release/verify_opus_140_android.sh | scripts/release/opus_140_android/*) ;;
        *) printf 'Signed source differs outside release tooling: %s\n' "$path" >&2; exit 1 ;;
    esac
done < <(git diff --name-only "$signed_sha" "$GITHUB_SHA")

gh api "$run" | jq -e --arg sha "$signed_sha" '
    .conclusion == "success" and .head_sha == $sha and .head_branch == "main"
    and .event == "workflow_dispatch" and .path == ".github/workflows/opus-official-release.yml"
'
gh api "$run/jobs" | jq -e 'any(.jobs[]; .name == "sign" and .conclusion == "success")'
gh api "$run/artifacts" | jq -e --arg digest "sha256:$digest" --argjson id "$artifact_id" '
    any(.artifacts[]; .id == $id and .name == "opus-signed-release"
        and (.expired | not) and .digest == $digest)
'
archive="$RUNNER_TEMP/opus-signed-1021.zip"
curl --fail --silent --show-error --location --retry 1 --retry-all-errors --retry-delay 2 \
    --connect-timeout 15 --max-time 90 --header "Authorization: Bearer $GH_TOKEN" \
    "https://api.github.com/repos/$GITHUB_REPOSITORY/actions/artifacts/$artifact_id/zip" --output "$archive"
printf '%s  %s\n' "$digest" "$archive" | sha256sum --strict --check
unzip -q "$archive" -d release
printf 'OPUS_SIGNED_SHA=%s\n' "$signed_sha" >> "$GITHUB_ENV"
