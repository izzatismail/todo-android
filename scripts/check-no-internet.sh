#!/bin/sh
# Fails if the built APK declares the INTERNET permission, or if it cannot be checked (AC-9).
# Usage: ANDROID_HOME=<sdk> scripts/check-no-internet.sh <apk>
set -eu

apk=${1:?usage: check-no-internet.sh <apk>}
aapt2="${ANDROID_HOME:?ANDROID_HOME is not set}/build-tools/36.0.0/aapt2"

permissions=$("$aapt2" dump permissions "$apk")
# A real dump always names the package; anything else means the check did not happen.
printf '%s\n' "$permissions" | grep -q '^package: ' || {
    echo "FAIL: unexpected aapt2 output" >&2
    exit 1
}
if printf '%s\n' "$permissions" | grep -q 'android\.permission\.INTERNET'; then
    echo "FAIL: the APK declares android.permission.INTERNET" >&2
    exit 1
fi
echo "OK: no INTERNET permission"
