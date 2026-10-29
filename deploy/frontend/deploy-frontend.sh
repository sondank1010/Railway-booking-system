#!/usr/bin/env bash
set -Eeuo pipefail
cd /opt/railway-booking/frontend
exec 9>.deploy.lock
flock -n 9 || { echo 'Another frontend deploy is running'; exit 1; }
image="${1:?Usage: bash deploy-frontend.sh ghcr.io/owner/image:commit}"
[[ "$image" =~ ^ghcr\.io/[a-z0-9._/-]+:[a-f0-9]{40}$ ]] || { echo 'Expected GHCR image with full commit SHA'; exit 1; }
test -s .env || { echo 'Create .env before deploying'; exit 1; }
previous="$(cat .current-image 2>/dev/null || true)"
export FRONTEND_IMAGE="$image"
docker compose -f compose.yml config --quiet
docker compose -f compose.yml pull frontend
if docker compose -f compose.yml up -d --wait --wait-timeout 120 frontend; then
  printf '%s\n' "$image" > .current-image
  echo "Frontend deployed: $image"
else
  docker compose -f compose.yml logs --tail 80 frontend
  if [[ -n "$previous" ]]; then
    echo "Restoring previous image: $previous"
    export FRONTEND_IMAGE="$previous"
    docker compose -f compose.yml up -d --wait --wait-timeout 120 frontend
  fi
  exit 1
fi
