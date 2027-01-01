#!/usr/bin/env bash
# Register, confirm and log in against the running stack (docker compose up).
# Other addresses: API=https://localhost/api CURL_OPTS=-k bash scripts/smoke.sh
set -euo pipefail
API=${API:-http://localhost:8080/api}
MAIL=${MAIL:-http://localhost:8025/api/v1}
# shellcheck disable=SC2086
curl() { command curl ${CURL_OPTS:-} "$@"; }
JAR=$(mktemp)
EMAIL="smoke$$@example.com"

for _ in $(seq 1 60); do
    curl -fs "$API/projects" >/dev/null && break
    sleep 2
done

curl -fs -c "$JAR" -b "$JAR" "$API/projects" >/dev/null
post() {
    local token
    token=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$JAR")
    curl -fsS -c "$JAR" -b "$JAR" -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $token" -d "$2" "$API$1"
}

post /auth/register "{\"firstName\":\"S\",\"lastName\":\"T\",\"email\":\"$EMAIL\",\"password\":\"Secret123\",\"birthdate\":\"1990-01-01\",\"profileType\":\"player\"}"
ID=$(curl -fsS "$MAIL/messages" | jq -r '.messages[0].ID')
TOKEN=$(curl -fsS "$MAIL/message/$ID" | jq -r '.Text' | grep -o 'token=[A-Za-z0-9_-]*' | cut -d= -f2)
post /auth/verify-email "{\"token\":\"$TOKEN\"}"
post /auth/login "{\"email\":\"$EMAIL\",\"password\":\"Secret123\"}" >/dev/null
curl -fsS -b "$JAR" "$API/auth/me" | jq -e --arg email "$EMAIL" '.email == $email' >/dev/null
echo "Smoke test passed."
