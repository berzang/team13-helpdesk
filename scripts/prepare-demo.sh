#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
PASSWORD="${DEMO_PASSWORD:-demo1234}"
STUDENT="student@helpdesk.test:$PASSWORD"
SUPERVISOR="supervisor@helpdesk.test:$PASSWORD"

fail() {
  echo "FAILED: $1" >&2
  exit 1
}

send() {
  curl -fsS -u "$1" -X "$2" -H 'Content-Type: application/json' -d "$4" "$BASE_URL$3"
}

report() {
  local ticket id
  ticket=$(send "$STUDENT" POST /api/tickets \
    "{\"title\": \"$1\", \"description\": \"Prepared for the demo\", \"category\": \"$2\", \"location\": \"$3\"}")
  id=$(echo "$ticket" | sed -E 's/^\{"id":([0-9]+).*/\1/')
  send "$SUPERVISOR" PUT "/api/tickets/$id/priority" "{\"priority\": \"$4\"}" > /dev/null
  echo "$id"
}

total=$(curl -fsS -D - -o /dev/null -u "$SUPERVISOR" "$BASE_URL/api/tickets?size=1" \
  | tr -d '\r' | awk 'tolower($1) == "x-total-count:" { print $2 }')
[ "$total" = 0 ] || fail "there are already $total tickets, start with an empty database"

tarik=$(curl -fsS -u "$SUPERVISOR" "$BASE_URL/api/technicians" \
  | sed -nE 's/.*"id":([0-9]+),"name":"Tarik Technician".*/\1/p')
[ -n "$tarik" ] || fail "technician Tarik was not found"

for title in "Printer does not print" "No sound in the lecture hall" "Mouse is missing" "Monitor flickers"; do
  id=$(report "$title" HARDWARE A101 LOW)
  send "$SUPERVISOR" POST "/api/tickets/$id/assign" "{\"technicianId\": $tarik}" > /dev/null
  echo "OK: ticket $id \"$title\" is assigned to Tarik"
done

fifth=$(report "No network in the lab" NETWORK C305 MEDIUM)
sixth=$(report "Office license has expired" SOFTWARE C310 MEDIUM)
echo "OK: tickets $fifth and $sixth have a priority and wait for a technician"
echo
echo "Request for part 3, after ticket $fifth was assigned to Tarik:"
echo "curl -u supervisor@helpdesk.test:$PASSWORD -H 'Content-Type: application/json' -d '{\"technicianId\": $tarik}' $BASE_URL/api/tickets/$sixth/assign"
