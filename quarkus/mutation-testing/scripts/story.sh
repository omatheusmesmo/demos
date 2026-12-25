#!/usr/bin/env bash
# Runs the three acts of each lab on copies under target/story and checks that each one ends as expected.
set -euo pipefail

cd "$(dirname "$0")/.."
story=target/story
code=src/main/java/dev/omatheusmesmo/demo/mutation

if ! grep -q '^ *@RolesAllowed("admin")' "labs/access/$code/OrderResource.java" \
  || ! grep -q '^ *@Transactional' "labs/transaction/$code/TransferService.java" \
  || grep -rqE 'otherRolesDoNotSeeTheOrders|nothingMovesWhenTheTargetDoesNotExist' labs/*/src/test; then
  echo "The sources are not in their first state. Undo the live changes with: make reset" >&2
  exit 1
fi

rm -rf "$story"
for act in deleted survivor killed; do
  mkdir -p "$story/$act"
  cp -r .mvn mvnw pom.xml labs "$story/$act"
  rm -rf "$story/$act"/labs/*/target
done
sed -i.bak '/^ *@RolesAllowed/d' "$story/deleted/labs/access/$code/OrderResource.java"
sed -i.bak '/^ *@Transactional/d' "$story/deleted/labs/transaction/$code/TransferService.java"
patch -s -p1 -d "$story/killed" < scripts/missing-test-access.patch
patch -s -p1 -d "$story/killed" < scripts/missing-test-transaction.patch

run() {
  local act=$1
  shift
  (cd "$story/$act" && ./mvnw -B test "$@" > run.log 2>&1) || touch "$story/$act/failed"
}

check() {
  local act=$1 title=$2 expected
  shift 2
  echo
  echo "== $title"
  if [ -e "$story/$act/failed" ]; then
    echo "The build failed, see $story/$act/run.log" >&2
    exit 1
  fi
  grep -E '^\[INFO\] Tests run: [0-9]+, .*Skipped: [0-9]+$|^Mutation testing:|^No test |BUILD SUCCESS' "$story/$act/run.log"
  for expected in "$@"; do
    if ! grep -qF "$expected" "$story/$act/run.log"; then
      echo "Expected to find: $expected" >&2
      exit 1
    fi
  done
}

echo "Running the three acts at the same time..."
run deleted &
run survivor -Dquarkus.mutation-testing.enabled=true &
run killed -Dquarkus.mutation-testing.enabled=true &
wait

check deleted "1. The rules are deleted, and the tests still pass" \
  "Tests run: 2, Failures: 0, Errors: 0, Skipped: 0" \
  "Tests run: 1, Failures: 0, Errors: 0, Skipped: 0"
check survivor "2. The mutation run notices" \
  "No test notices when OrderResource#orders is no longer @RolesAllowed." \
  "No test notices when TransferService#transfer is no longer @Transactional."
check killed "3. With the missing tests, the mutants are killed" \
  "2 mutants, 2 killed, 0 survived" \
  "1 mutants, 1 killed, 0 survived"

echo
echo "The three acts of both labs ended as expected."
