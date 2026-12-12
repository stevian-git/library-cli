#!/usr/bin/env bash
# Builds the Library CLI and starts a fresh, in-memory session.
# All data lives in memory only, so every execution starts with no users and no books.
set -euo pipefail

cd "$(dirname "$0")"

# Build output goes to stderr so stdout carries nothing but application output.
./mvnw --quiet --batch-mode -Dstyle.color=never -DskipTests package 1>&2

# Show the "$ " prompt only when a human is at the terminal; never when input is piped.
INTERACTIVE=false
if [ -t 0 ] && [ -t 1 ]; then
  INTERACTIVE=true
fi

exec java -Dlibrary.interactive="$INTERACTIVE" -jar target/library-cli.jar
