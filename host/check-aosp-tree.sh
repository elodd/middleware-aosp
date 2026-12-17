#!/usr/bin/env bash
# Checks an AOSP checkout before you build: the files and anchor lines that the integration
# steps depend on, and whether the middleware sources are already copied into the tree.
#
# Usage: bash host/check-aosp-tree.sh /path/to/aosp
# Exit status is 0 when every required check passes, 1 otherwise.
set -uo pipefail

if [[ $# -ne 1 ]]; then
    echo "usage: $0 <aosp-root>" >&2
    exit 2
fi

AOSP="$1"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
failures=0

# check <description> <file> <fixed-string anchor>
check() {
    local desc="$1" file="$2" anchor="$3"
    if [[ ! -f "$file" ]]; then
        echo "FAIL  $desc: file not found: ${file#"$AOSP"/}"
        failures=$((failures + 1))
    elif grep -qF -- "$anchor" "$file"; then
        echo "ok    $desc"
    else
        echo "FAIL  $desc: anchor '$anchor' not found in ${file#"$AOSP"/}"
        failures=$((failures + 1))
    fi
}

# dir_exists <description> <directory>
dir_exists() {
    if [[ -d "$2" ]]; then
        echo "ok    $1"
    else
        echo "FAIL  $1: missing directory ${2#"$AOSP"/}"
        failures=$((failures + 1))
    fi
}

echo "==> Required anchors"
check "manifest root element" \
    "$AOSP/frameworks/base/core/res/AndroidManifest.xml" "<manifest"
check "SystemServer startOtherServices()" \
    "$AOSP/frameworks/base/services/core/java/com/android/server/SystemServer.java" \
    "startOtherServices"
check "service_contexts has entries" \
    "$AOSP/system/sepolicy/private/service_contexts" "u:object_r"

echo "==> Target directories"
dir_exists "core java sources" "$AOSP/frameworks/base/core/java"
dir_exists "services core sources" "$AOSP/frameworks/base/services/core/java"
dir_exists "servicestests module" "$AOSP/frameworks/base/services/tests/servicestests"

echo "==> Middleware sources in the tree"
copied=0
missing=0
while IFS= read -r src; do
    rel="${src#"$ROOT"/src/}"
    if [[ -f "$AOSP/$rel" ]]; then
        copied=$((copied + 1))
    else
        missing=$((missing + 1))
        echo "todo  not copied yet: $rel"
    fi
done < <(find "$ROOT/src/frameworks" "$ROOT/src/system" -type f)
echo "info  $copied file(s) present, $missing not yet copied"

echo "==> Build rules"
if grep -rqF "core/java/**/*.aidl" "$AOSP/frameworks/base" --include=Android.bp 2>/dev/null; then
    echo "ok    core/java globs *.aidl files"
else
    echo "warn  could not confirm that core/java globs *.aidl; add IMiddlewareService.aidl to its srcs"
fi

echo
if [[ $failures -eq 0 ]]; then
    echo "All required checks passed."
    exit 0
fi
echo "$failures required check(s) failed."
exit 1
