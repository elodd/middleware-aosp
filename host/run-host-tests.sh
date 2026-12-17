#!/usr/bin/env bash
# Builds the middleware code and its unit tests on a plain JDK, then runs them with JUnit 4.
#
# The Android classes come from host/stubs. On a device build, the framework classes and the
# AIDL-generated stub are used instead, so this script is for fast local checks only.
#
# Needs JUnit 4 and Hamcrest jars. Set JUNIT_JAR and HAMCREST_JAR, or leave them unset to
# search the usual places.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/host/out"

find_jar() {
    find /usr/share/java "$HOME/.m2" /usr/local/share/java /opt -name "$1" 2>/dev/null | head -n 1 || true
}

JUNIT_JAR="${JUNIT_JAR:-$(find_jar 'junit-4*.jar')}"
HAMCREST_JAR="${HAMCREST_JAR:-$(find_jar 'hamcrest-core*.jar')}"

if [[ -z "$JUNIT_JAR" || -z "$HAMCREST_JAR" ]]; then
    echo "error: JUnit 4 and Hamcrest jars not found. Set JUNIT_JAR and HAMCREST_JAR." >&2
    exit 1
fi

rm -rf "$OUT"
mkdir -p "$OUT/main" "$OUT/test"

echo "==> Compiling production code and host stubs"
mapfile -t MAIN_SRC < <(find \
    "$ROOT/host/stubs" \
    "$ROOT/src/frameworks/base/core/java/com/example/middleware" \
    "$ROOT/src/frameworks/base/services/core/java/com/example/middleware" \
    -name '*.java')
javac -Xlint:all -d "$OUT/main" "${MAIN_SRC[@]}"

echo "==> Compiling unit tests"
TEST_DIR="$ROOT/src/frameworks/base/services/tests/servicestests"
mapfile -t TEST_SRC < <(find "$TEST_DIR" -name '*.java')
CP="$OUT/main:$JUNIT_JAR:$HAMCREST_JAR"
javac -Xlint:all -cp "$CP" -d "$OUT/test" "${TEST_SRC[@]}"

# Turn each test file's path into a fully qualified class name.
mapfile -t TEST_CLASSES < <(for f in "${TEST_SRC[@]}"; do
    rel="${f##*/servicestests/src/}"
    rel="${rel%.java}"
    echo "${rel//\//.}"
done)

echo "==> Running ${#TEST_CLASSES[@]} test classes"
java -cp "$OUT/test:$CP" org.junit.runner.JUnitCore "${TEST_CLASSES[@]}"
