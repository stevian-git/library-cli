#!/usr/bin/env bash
# Builds the Library CLI and starts a fresh, in-memory session.
# All data lives in memory only, so every execution starts with no users and no books.
set -euo pipefail

cd "$(dirname "$0")"

JAR="target/library-cli.jar"

# A human is at the terminal (vs. piped input from a test). Only then do we show the prompt
# and progress messages, so piped runs keep stdout and stderr free of anything extra.
INTERACTIVE=false
if [ -t 0 ] && [ -t 1 ]; then
  INTERACTIVE=true
fi

if [ "$INTERACTIVE" = true ] && [ ! -f "$JAR" ]; then
  echo "Building library-cli (first run downloads dependencies, this may take a minute)..." >&2
fi

# Build output goes to stderr so stdout carries nothing but application output.
./mvnw --quiet --batch-mode -Dstyle.color=never -DskipTests package 1>&2

exec java -Dlibrary.interactive="$INTERACTIVE" -jar "$JAR"
