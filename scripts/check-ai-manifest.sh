#!/usr/bin/env bash
# Checks a merged manifest. Usage: scripts/check-ai-manifest.sh <AndroidManifest.xml> <standard|ai>
#   standard: no INTERNET and no ACCESS_NETWORK_STATE (the normal build has no network access)
#   ai:       INTERNET only (the optional AI edition), still no ACCESS_NETWORK_STATE
set -euo pipefail
manifest="${1:?manifest path}"; edition="${2:?standard|ai}"
has() { grep -q "android.permission.$1" "$manifest"; }
if has ACCESS_NETWORK_STATE; then echo "FAIL: ACCESS_NETWORK_STATE is requested" >&2; exit 1; fi
case "$edition" in
  standard) if has INTERNET; then echo "FAIL: the normal build requests INTERNET" >&2; exit 1; fi ;;
  ai) if ! has INTERNET; then echo "FAIL: the AI edition does not request INTERNET" >&2; exit 1; fi ;;
  *) echo "unknown edition $edition" >&2; exit 2 ;;
esac
echo "PASS: the $edition manifest has the expected network permissions."
