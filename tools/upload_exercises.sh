#!/bin/bash
# Copies the 3D exercises to our own Cloudflare R2 storage, so that the app no longer depends on the library's GitHub page.
#
#   R2_ACCOUNT_ID=... R2_BUCKET=... AWS_ACCESS_KEY_ID=... AWS_SECRET_ACCESS_KEY=... tools/upload_exercises.sh <checkout>
#
# Every version of the library gets its own folder and nothing is ever deleted, because apps in use still ask for the old one.
# Running it again only sends what is missing.
set -euo pipefail
version=$(git -C "$1" rev-parse --short=12 HEAD)
export AWS_DEFAULT_REGION=auto
# R2 doesn't know the checksums that newer versions of the aws command add.
export AWS_REQUEST_CHECKSUM_CALCULATION=when_required AWS_RESPONSE_CHECKSUM_VALIDATION=when_required
aws s3 sync "$1/data" "s3://$R2_BUCKET/$version" --only-show-errors --size-only \
  --endpoint-url "${R2_ENDPOINT:-https://$R2_ACCOUNT_ID.r2.cloudflarestorage.com}" \
  --cache-control "public, max-age=31536000, immutable"
echo "Done. In ExerciseFiles.kt, SOURCE becomes https://<address of the bucket>/$version"
