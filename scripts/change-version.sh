#!/usr/bin/env bash
set -euo pipefail
umask 077

VERSION="${1:?usage: scripts/change-version.sh VERSION, for example v0.9.0}"
BASE_URL="${2:-http://localhost:8080}"
LOGIN="supervisor@helpdesk.test:${DEMO_PASSWORD:-demo1234}"

fail() {
  echo "FAILED: $1" >&2
  exit 1
}

running_version() {
  curl -fs --max-time 5 "$BASE_URL/actuator/info" | sed -E 's/.*"version":"([^"]*)".*/\1/'
}

count_tickets() {
  curl -fs --max-time 5 -D - -o /dev/null -u "$LOGIN" "$BASE_URL/api/tickets?size=1" \
    | tr -d '\r' | awk 'tolower($1) == "x-total-count:" { print $2 }'
}

[ -f .env ] || fail "copy .env.example to .env first"
docker image inspect "helpdesk:$VERSION" > /dev/null 2>&1 || fail "image helpdesk:$VERSION is not loaded"

if old=$(running_version); then
  tickets=$(count_tickets)
  hint="Go back with: scripts/change-version.sh $old"
  echo "Running: $old with $tickets tickets"
else
  tickets=
  hint="Start the last version that worked with: scripts/change-version.sh VERSION"
  echo "Running: no version answers, so the number of tickets cannot be compared"
fi

mkdir -p backups
backup="backups/$(date +%Y%m%d-%H%M%S)-before-$VERSION.sql"
docker compose exec -T db pg_dump --username helpdesk --clean --if-exists helpdesk > "$backup"
[ -s "$backup" ] || fail "the backup is empty"
echo "Backup: $backup"

grep -v '^APP_VERSION=' .env > .env.new || true
echo "APP_VERSION=$VERSION" >> .env.new
mv .env.new .env

start=$SECONDS
APP_VERSION="$VERSION" docker compose up --detach --no-build
until [ "$(running_version || true)" = "$VERSION" ] \
  && curl -fs --max-time 5 "$BASE_URL/actuator/health" | grep -q '"status":"UP"'; do
  [ $((SECONDS - start)) -lt 60 ] \
    || fail "$VERSION is not UP after 60 seconds. $hint"
  sleep 1
done

now=$(count_tickets)
[ -z "$tickets" ] || [ "$now" = "$tickets" ] || fail "the number of tickets changed from $tickets to $now. $hint"
echo "OK: $VERSION is UP after $((SECONDS - start)) seconds and has $now tickets"
