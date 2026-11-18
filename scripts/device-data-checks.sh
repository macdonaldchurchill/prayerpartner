#!/usr/bin/env bash
# Runs on an Android emulator in CI (Milestone 2, plan section 6.3).
# Checks the app's REAL stored data on each Android version:
#   1. prayer data survives a full device restart;
#   2. Android backup leaves prayer data OUT unless the backup is end-to-end
#      encrypted, and a restore brings back exactly what was backed up;
#   3. on Android 9+, an encrypted backup includes prayer data and restores it.
set -euo pipefail

PKG=app.prayerhelper.android
RUNNER="$PKG.test/androidx.test.runner.AndroidJUnitRunner"
CLASS="$PKG.DeviceDataChecks"

log() { echo; echo "=== $*"; }
sh_adb() { adb shell "$@" | tr -d '\r'; }

check() {
  local method=$1; shift
  local extra=""
  while [ $# -gt 0 ]; do extra="$extra -e $1 $2"; shift 2; done
  local out
  out=$(adb shell am instrument -w -e deviceChecks true $extra -e class "$CLASS#$method" "$RUNNER" | tr -d '\r')
  if [[ "$out" == *"OK (1 test)"* ]]; then
    echo "PASS: $method $extra"
  else
    echo "$out"
    echo "FAIL: $method $extra"
    exit 1
  fi
}

wait_for_boot() {
  adb wait-for-device
  until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 3; done
  sleep 10
}

backup_status() { sh_adb run-as "$PKG" cat no_backup/backup/last-backup.properties 2>/dev/null || true; }

SDK=$(sh_adb getprop ro.build.version.sdk)
log "Android API level $SDK"
./gradlew --stacktrace installDebug installDebugAndroidTest

log "1. Prayer data survives a device restart"
check seedPrayerData
check verifyPrayerDataPresent
adb reboot
wait_for_boot
check verifyPrayerDataPresent
check verifyDatabaseHealthy

log "2. Backup setup (local backup transport)"
sh_adb bmgr enable true
TRANSPORTS=$(sh_adb bmgr list transports)
echo "$TRANSPORTS"
TRANSPORT=$(echo "$TRANSPORTS" | tr -d ' *' | grep -i 'localtransport' | head -n 1 || true)
[ -n "$TRANSPORT" ] || { echo "FAIL: no local backup transport on this emulator"; exit 1; }
echo "Transport: $TRANSPORT"
sh_adb bmgr transport "$TRANSPORT"

run_backup() {
  local params=$1
  sh_adb settings put secure backup_local_transport_parameters "$params"
  sh_adb run-as "$PKG" rm -f no_backup/backup/last-backup.properties || true
  sh_adb bmgr backupnow "$PKG" || true
  echo "--- Backup record written by the app:"
  backup_status
}

restore_into_clean_app() {
  sh_adb pm clear "$PKG"
  # Newer Android needs the restore set token: "bmgr restore <token> <package>".
  local token
  token=$(sh_adb bmgr list sets | awk -F: 'NF>1 {gsub(/ /, "", $1); print $1; exit}')
  echo "Restore set token: ${token:-none}"
  if [ -n "$token" ]; then
    sh_adb bmgr restore "$token" "$PKG" || true
  else
    sh_adb bmgr restore "$PKG" || true
  fi
  sleep 5
}

log "2a. Backup WITHOUT end-to-end encryption: prayer data must be left out"
run_backup "fake_encryption_flag=false"
STATUS=$(backup_status)
if [ -n "$STATUS" ]; then
  case "$STATUS" in *includedPrayerData=false*) ;; *) echo "FAIL: prayer data was included in an unencrypted backup"; exit 1 ;; esac
  case "$STATUS" in *prayerhelper.db*) echo "FAIL: the database file was written to an unencrypted backup"; exit 1 ;; esac
  SETTINGS_BACKED_UP=true
  echo "PASS: the app ran the backup and left prayer data out"
else
  # Android 12+ may refuse the whole unencrypted backup before the app is asked.
  [ "$SDK" -ge 31 ] || { echo "FAIL: no backup ran on API $SDK"; exit 1; }
  SETTINGS_BACKED_UP=false
  echo "PASS: Android refused the unencrypted backup entirely (dataExtractionRules safeguard)"
fi
restore_into_clean_app
check verifyAfterRestore expectPrayerData false expectSettings "$SETTINGS_BACKED_UP"
echo "PASS: after restore, no prayer data came back"

log "2b. Backup with (simulated) end-to-end encryption"
# The local test transport reports Android's TEST-ONLY encryption flag. Debug builds
# (like this one) accept it so the encrypted path can be proved end to end; release
# builds accept only the real flag (unit-tested in BackupPolicyTest).
check seedPrayerData
run_backup "fake_encryption_flag=true,is_encrypted=true"
STATUS=$(backup_status)
[ -n "$STATUS" ] || { echo "FAIL: no backup ran with encryption reported"; exit 1; }
if [ "$SDK" -ge 28 ]; then
  case "$STATUS" in *includedPrayerData=true*) ;; *) echo "FAIL: encrypted backup on API $SDK left prayer data out"; exit 1 ;; esac
  # Newer Android reports the real encryption flag (is_encrypted=true); older
  # versions only the test-only flag, which debug builds accept.
  case "$STATUS" in *reason=INCLUDED_ENCRYPTED*|*reason=INCLUDED_TEST_ENCRYPTION*) ;; *) echo "FAIL: unexpected reason"; exit 1 ;; esac
  case "$STATUS" in *prayerhelper.db*) ;; *) echo "FAIL: the database file was not written"; exit 1 ;; esac
  EXPECT=true
else
  case "$STATUS" in *includedPrayerData=false*) ;; *) echo "FAIL: Android 8 must never include prayer data"; exit 1 ;; esac
  case "$STATUS" in *reason=EXCLUDED_ANDROID_TOO_OLD*) ;; *) echo "FAIL: unexpected reason"; exit 1 ;; esac
  EXPECT=false
fi
restore_into_clean_app
check verifyAfterRestore expectPrayerData "$EXPECT" expectSettings true
check verifyDatabaseHealthy
echo "PASS: restore brought back exactly what the backup contained (prayer data: $EXPECT)"

log "2c. The user's switch turns prayer data off even when encrypted"
# Turn the switch off through the app's own settings store, then back up encrypted.
check setBackupSwitch switchOff true
run_backup "fake_encryption_flag=true,is_encrypted=true"
STATUS=$(backup_status)
case "$STATUS" in
  *reason=EXCLUDED_USER_SWITCHED_OFF*) ;;
  *) echo "FAIL: the switch was not honoured"; exit 1 ;;
esac
echo "PASS: switched off means left out"

log "All on-device data checks passed on API $SDK"
