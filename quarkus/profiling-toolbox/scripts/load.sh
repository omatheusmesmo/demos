#!/usr/bin/env bash
# Generates an open-model load with the wrk2 binding of Hyperfoil, through JBang.
# Usage: load.sh <path> [rate] [duration] [connections]
set -euo pipefail

PATH_=${1:?usage: load.sh <path> [rate] [duration] [connections]}
RATE=${2:-200}
DURATION=${3:-30s}
CONNECTIONS=${4:-100}

jbang wrk2@hyperfoil \
    -t2 -c"$CONNECTIONS" -d"$DURATION" -R "$RATE" --latency \
    "${BASE_URL:-http://localhost:8080}$PATH_"
