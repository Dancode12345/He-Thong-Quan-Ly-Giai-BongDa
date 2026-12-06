#!/bin/sh
set -eu
cd "$(dirname "$0")"
./mvnw -B clean verify
exec ./mvnw -B -f dev-runner/pom.xml compile exec:exec "$@"
