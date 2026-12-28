#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
PASSWORD="${DEMO_PASSWORD:-demo1234}"
LOGIN="student@helpdesk.test:$PASSWORD"

fail() {
  echo "FAILED: $1" >&2
  exit 1
}

start=$SECONDS
until curl -fs "$BASE_URL/actuator/health" 2>/dev/null | grep -q '"status":"UP"'; do
  [ $((SECONDS - start)) -lt 60 ] || fail "application is not UP after 60 seconds"
  sleep 1
done
echo "OK: health is UP after $((SECONDS - start)) seconds"

echo "OK: version $(curl -fs "$BASE_URL/actuator/info")"

curl -fs "$BASE_URL/" | grep -q '<title>IT Help Desk</title>' || fail "the web page is not shown"
echo "OK: web page is shown"

status=$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/api/tickets")
[ "$status" = 401 ] || fail "request without login returned $status instead of 401"
echo "OK: request without login is rejected"

ticket=$(curl -fs -u "$LOGIN" -H 'Content-Type: application/json' \
  -d '{"title": "Smoke test", "description": "Created by scripts/smoke-test.sh", "category": "SOFTWARE", "location": "Test"}' \
  "$BASE_URL/api/tickets") || fail "ticket could not be created"
id=$(echo "$ticket" | sed -E 's/^\{"id":([0-9]+).*/\1/')
curl -fs -u "$LOGIN" "$BASE_URL/api/tickets/$id" | grep -q '"status":"NEW"' || fail "ticket $id could not be read"
echo "OK: ticket $id was created and read"
