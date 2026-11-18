#!/usr/bin/env bash
# Fails if the built APK requests network access (approved rule R20:
# Phase 1 has no network access). Prints every permission the APK requests.
#
# Usage: scripts/check-apk-permissions.sh path/to/app.apk
set -euo pipefail

apk="${1:?usage: $0 path/to/app.apk}"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$sdk" && -f local.properties ]]; then
  sdk="$(sed -n 's/^sdk\.dir=//p' local.properties)"
fi
aapt2="$(ls -d "$sdk"/build-tools/*/aapt2 2>/dev/null | sort -V | tail -n 1)"
if [[ ! -x "$aapt2" ]]; then
  echo "ERROR: aapt2 not found under \$ANDROID_HOME/build-tools" >&2
  exit 2
fi

echo "Permissions requested by $(basename "$apk"):"
permissions="$("$aapt2" dump permissions "$apk")"
echo "$permissions"

forbidden=(android.permission.INTERNET android.permission.ACCESS_NETWORK_STATE)
failed=0
for permission in "${forbidden[@]}"; do
  if grep -q "uses-permission: name='$permission'" <<<"$permissions"; then
    echo "FAIL: APK requests $permission" >&2
    failed=1
  fi
done

if [[ $failed -ne 0 ]]; then
  exit 1
fi
echo "PASS: the APK does not request internet or network-state access."
