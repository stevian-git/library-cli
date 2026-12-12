#!/usr/bin/env bash
# End-to-end test: drives the real ./start.sh exactly as the evaluator would (piped stdin)
# and diffs its stdout against the acceptance script. Also checks that a second run starts
# from a clean state.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SCENARIO="$ROOT/src/test/resources/acceptance/library-scenario.txt"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

grep '^\$ ' "$SCENARIO" | sed 's/^\$ //' > "$WORK/input.txt"
grep -v -e '^\$ ' -e '^#' -e '^$' "$SCENARIO" > "$WORK/expected.txt"

echo "[1/2] Acceptance scenario via start.sh"
"$ROOT/start.sh" < "$WORK/input.txt" > "$WORK/actual.txt"
if ! diff -u "$WORK/expected.txt" "$WORK/actual.txt"; then
  echo "FAIL: output differs from acceptance script (- expected, + actual)"
  exit 1
fi
echo "      PASS ($(wc -l < "$WORK/expected.txt" | tr -d ' ') lines match)"

echo "[2/2] Fresh environment on every run"
ACTUAL="$(printf 'login admin\nlist\n' | "$ROOT/start.sh")"
EXPECTED=$'Hello, admin!\nYou have access to library management.\nNo books are registered'
if [ "$ACTUAL" != "$EXPECTED" ]; then
  echo "FAIL: second run is not clean. Got:"
  echo "$ACTUAL"
  exit 1
fi
echo "      PASS (no data carried over)"
