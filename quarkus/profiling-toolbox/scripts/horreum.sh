#!/usr/bin/env bash
# Uploads one benchmark result JSON to Horreum, the Quarkus performance result store.
# Requires HORREUM_URL, HORREUM_API_KEY, HORREUM_TEST and HORREUM_OWNER.
# Usage: horreum.sh <result.json>
set -euo pipefail

FILE=${1:?usage: horreum.sh <result.json>}
: "${HORREUM_URL:?HORREUM_URL is required}"
: "${HORREUM_API_KEY:?HORREUM_API_KEY is required}"
: "${HORREUM_TEST:?HORREUM_TEST is required}"
: "${HORREUM_OWNER:?HORREUM_OWNER is required}"

ACCESS=${HORREUM_ACCESS:-PRIVATE}
START=${HORREUM_START:-$(date -u -d @"$(stat -c %Y "$FILE")" +%Y-%m-%dT%H:%M:%SZ)}
STOP=${HORREUM_STOP:-$START}

QUERY=$(python3 -c 'import urllib.parse, sys; print(urllib.parse.urlencode(dict(a.split("=", 1) for a in sys.argv[1:])))' \
    "test=$HORREUM_TEST" \
    "start=$START" \
    "stop=$STOP" \
    "owner=$HORREUM_OWNER" \
    "access=$ACCESS")

curl -fsS -X POST \
    -H 'Content-Type: application/json' \
    -H "X-Horreum-API-Key: $HORREUM_API_KEY" \
    --data-binary "@$FILE" \
    "$HORREUM_URL/api/run/data?$QUERY"
echo
