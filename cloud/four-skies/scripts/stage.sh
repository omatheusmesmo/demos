#!/usr/bin/env bash
# Runs the four applications and the stage until Ctrl+C.
set -euo pipefail
cd "$(dirname "$0")/.."

key=target/throwaway.pem
mkdir -p target
[ -f "$key" ] || openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$key" 2>/dev/null

trap 'kill $(jobs -p) 2>/dev/null; wait' EXIT
for app in aws azure gcp oci stage; do
  java -Xmx192m -Dquarkus.profile=local -Dfour-skies.throwaway-key="$PWD/$key" \
    -jar "$app/target/quarkus-app/quarkus-run.jar" >"target/$app.log" 2>&1 &
done
echo "The stage opens at http://localhost:8080, the logs are in target/*.log"
wait
