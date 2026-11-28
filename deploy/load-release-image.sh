#!/usr/bin/env bash
set -euo pipefail

[[ "$archive_url" == https://* && "$archive_digest" =~ ^[0-9a-f]{64}$ ]]
archive=$(mktemp)
trap 'rm -f "$archive"' EXIT

curl --fail --silent --show-error --proto '=https' --connect-timeout 10 --max-time 600 \
    --output "$archive" "$archive_url"
printf '%s  %s\n' "$archive_digest" "$archive" | sha256sum --check --status
python3 -c '
import shutil
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as image_zip, image_zip.open("vote-image.tar.gz") as image:
    shutil.copyfileobj(image, sys.stdout.buffer)
' "$archive" | sudo -n docker load
