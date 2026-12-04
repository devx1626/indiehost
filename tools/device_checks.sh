#!/usr/bin/env bash
# Device verification for IndieHost, run from a workstation with a working adb.
#
# This repository's build container has a broken aarch64 adb and no shell uid
# that can install packages, so instrumented/manual tests cannot run there.
# Run this script on your own machine with the phone connected and USB debugging
# authorised. It never commits, packages or uploads game data.
#
#   tools/device_checks.sh --help
#   tools/device_checks.sh --all
#   tools/device_checks.sh --all --attest reports/device-2026-11-28.txt
#   tools/device_checks.sh --dao
#   tools/device_checks.sh --fixture
#   tools/device_checks.sh --perf
#   tools/device_checks.sh --clean
#
# Contract: PASS/FAIL/SKIP counters; exit 0 = all checks passed, 1 = a check
# failed, 2 = a usage/device problem. SKIP means "not applicable on this
# device" and always prints a reason; it is never a silent pass. Every device
# property this script changes is snapshotted first and restored by the EXIT
# and INT/TERM traps, as is the synthetic fixture.

set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
TEST_APK="$ROOT/library/build/outputs/apk/androidTest/debug/library-debug-androidTest.apk"
TEST_RUNNER="androidx.test.runner.AndroidJUnitRunner"
TEST_PKG="com.indiehost.library.test"
DEVICE_DIR="/sdcard/IndieHostDeviceCheck"
ADB="${ADB:-adb}"

PASS=0
FAIL=0
SKIP=0
CREATED_FIXTURE=0
CLEAN_REQUESTED=0
FINISHED=0
HOST_TMP=""          # host-side temp dir for the synthetic fixture, cleaned by finalise
ATTEST_PATH=""
MODES=()
ATTEMPTED=()          # "MT-nn=<status or reason>", in run order
INSTRUMENTED=()       # "GameDaoTest=<status>", in run order

# Device properties are snapshotted by name and restored in reverse order.
# Parallel indexed arrays keep this compatible with bash 3 (macOS ships 3.2).
SNAPSHOT_NAMES=()
SNAPSHOT_VALUES=()

# Cached device identity, also used by the attestation when adb later fails.
DEV_MODEL="unavailable"
DEV_BRAND="unavailable"
DEV_DEVICE="unavailable"
DEV_PRODUCT="unavailable"
DEV_FINGERPRINT="unavailable"
DEV_RELEASE="unavailable"
DEV_SDK="unavailable"
DEV_SERIAL="unavailable"
DEV_KERNEL="unavailable"
DEV_PAGE_SIZE="unavailable"

usage() {
  cat <<'EOF'
Usage: tools/device_checks.sh [mode] ... [--attest <path>]

Modes (combine as needed; default is --all):
  --all        install APKs, run GameDaoTest, create the MV fixture, launch the app
  --install    install the debug APK and the library androidTest APK
  --replace    uninstall the installed app first (drops its pins), then install
  --dao        run the instrumented Room DAO test
  --fixture    push a synthetic MV folder to /sdcard/IndieHostDeviceCheck
  --launch     start IndieHost on the device
  --perf       print cold-start, warm-resume and memory output for COMPATIBILITY.md
  --clean      remove only /sdcard/IndieHostDeviceCheck from the device
  --attest <path>
               write a plain-text attestation: UTC/local date, device identity,
               APK SHA-256 (when present), PASS/FAIL/SKIP counts, exit code and
               the MT cases attempted (including SKIP reasons)
  --help       show this text

Exit codes: 0 all checks passed; 1 a check failed; 2 usage/device problem.
SKIP means "not applicable on this device" and always prints a reason.
On failure, interruption or normal exit the script restores every device
property it changed and removes the synthetic fixture it created.

Environment:
  ADB              path to adb (default: adb)
  ANDROID_SERIAL   device serial when more than one device is connected

Manual steps after --fixture:
  1. In IndieHost open Settings -> Library, tap Add folder and pick "IndieHostDeviceCheck".
  2. Wait for the scan message, then open the row named "MVGame".
  3. Tap Play and check MT-29: it loads offline, fullscreen, with no browser UI.
  4. Remove the fixture with --clean when done.

Only synthetic HTML/JS written by this script is pushed. No copyrighted game
file, save or screenshot is ever copied to or from the device by this script.
No network call is made; the report stays on the workstation.
EOF
}

die() { echo "device_checks: $*" >&2; exit 2; }

pass() { PASS=$((PASS + 1)); echo "PASS: $*"; }
fail() { FAIL=$((FAIL + 1)); echo "FAIL: $*" >&2; }
skip() { SKIP=$((SKIP + 1)); echo "SKIP: $*"; }

# Record a case as attempted. This never claims the manual steps were executed.
attempt_case() { ATTEMPTED+=("$1=$2"); echo "attempted: $1: $2"; }

# SKIP is reserved for "not applicable on this device"; the reason is both
# printed and carried into the attestation so it cannot be read as a pass.
skip_case() {
  local case="$1"
  shift
  local reason="$*"
  ATTEMPTED+=("$case=SKIP: $reason")
  skip "$case not applicable on this device: $reason"
}

# --- generic device-property snapshot/restore -------------------------------

snapshot_index() {
  local name="$1" i
  for ((i = 0; i < ${#SNAPSHOT_NAMES[@]}; i++)); do
    if [ "${SNAPSHOT_NAMES[$i]}" = "$name" ]; then
      printf '%s\n' "$i"
      return 0
    fi
  done
  return 1
}

# snapshot_property <name> -> prints the original value (empty if unset).
# Calling it twice for the same property keeps the first, pre-change value.
snapshot_property() {
  local name="$1" idx value
  idx="$(snapshot_index "$name" || true)"
  if [ -n "$idx" ]; then
    printf '%s\n' "${SNAPSHOT_VALUES[$idx]}"
    return 0
  fi
  value="$({ adb_cmd shell getprop "$name" 2>/dev/null || adb_cmd getprop "$name" 2>/dev/null || true; } | tr -d '\r' | head -1)"
  SNAPSHOT_NAMES+=("$name")
  SNAPSHOT_VALUES+=("$value")
  printf '%s\n' "$value"
}

# Any mode that changes a device property MUST go through this wrapper: it
# snapshots the old value first, so the traps can restore it even on failure.
# A future mode changing density (setprop ro.screen.density) or window size
# (wm size) must call snapshot_property before changing it and restore_property
# afterwards; the generic helpers above serve both. No current mode changes
# density or window size, so there is no silent mutable device state.
set_device_property() {
  local name="$1" value="$2"
  snapshot_property "$name" >/dev/null
  adb_cmd shell "setprop '$name' '$value'"
  echo "set device property $name=$value (original snapshotted for restore)"
}

# restore_property <name> is a no-op when the property was never snapshotted.
restore_property() {
  local name="$1" idx value
  idx="$(snapshot_index "$name" || true)"
  [ -n "$idx" ] || return 0
  value="${SNAPSHOT_VALUES[$idx]}"
  if [ -z "$value" ]; then
    adb_cmd shell "setprop '$name' ''"
  else
    adb_cmd shell "setprop '$name' '$value'"
  fi
  echo "restored device property $name to '${value:-<empty>}'"
}

restore_all_properties() {
  local i
  for ((i = ${#SNAPSHOT_NAMES[@]} - 1; i >= 0; i--)); do
    restore_property "${SNAPSHOT_NAMES[$i]}" || true
  done
  SNAPSHOT_NAMES=()
  SNAPSHOT_VALUES=()
}

# --- adb helpers ------------------------------------------------------------

ADB_ARGS=()
adb_cmd() {
  if [ "${#ADB_ARGS[@]}" -gt 0 ]; then
    "$ADB" "${ADB_ARGS[@]}" "$@"
  else
    "$ADB" "$@"
  fi
}

getprop_value() {
  { adb_cmd shell getprop "$1" 2>/dev/null || adb_cmd getprop "$1" 2>/dev/null || true; } \
    | tr -d '\r' | head -1
}

require_adb() {
  command -v "$ADB" >/dev/null 2>&1 || die "adb not found; set ADB=/path/to/adb"
  adb_cmd start-server >/dev/null 2>&1 || true
  local devices
  devices="$({ adb_cmd devices 2>/dev/null || true; } | awk 'NR > 1 && $2 == "device" {print $1}')"
  [ -n "$devices" ] || die "no authorised device found; check 'adb devices'"
  if [ -n "${ANDROID_SERIAL:-}" ]; then
    ADB_ARGS=(-s "$ANDROID_SERIAL")
  else
    local count
    count="$(printf '%s\n' "$devices" | grep -c .)"
    [ "$count" -eq 1 ] || die "$count devices found; set ANDROID_SERIAL=<serial>"
    ADB_ARGS=(-s "$(printf '%s\n' "$devices" | head -1)")
  fi

  DEV_MODEL="$(getprop_value ro.product.model)"
  DEV_BRAND="$(getprop_value ro.product.brand)"
  DEV_DEVICE="$(getprop_value ro.product.device)"
  DEV_PRODUCT="$(getprop_value ro.product.name)"
  DEV_FINGERPRINT="$(getprop_value ro.build.fingerprint)"
  DEV_RELEASE="$(getprop_value ro.build.version.release)"
  DEV_SDK="$(getprop_value ro.build.version.sdk)"
  DEV_SERIAL="$(getprop_value ro.serialno)"
  [ -n "$DEV_SERIAL" ] || DEV_SERIAL="$ANDROID_SERIAL"
  DEV_KERNEL="$({ adb_cmd shell uname -r 2>/dev/null || true; } | tr -d '\r')"
  DEV_PAGE_SIZE="$({ adb_cmd shell getconf PAGE_SIZE 2>/dev/null || true; } | tr -d '\r')"

  echo "device: $DEV_MODEL / Android $DEV_RELEASE (API $DEV_SDK)"
  echo "identity: brand=$DEV_BRAND device=$DEV_DEVICE product=$DEV_PRODUCT serial=$DEV_SERIAL"
  echo "fingerprint: $DEV_FINGERPRINT"
  echo "kernel: $DEV_KERNEL"
  echo "page size: $DEV_PAGE_SIZE"
}

# --- modes ------------------------------------------------------------------

install_apks() {
  [ -f "$APK" ] || die "missing $APK (run: gradle :app:assembleDebug)"
  [ -f "$TEST_APK" ] || die "missing $TEST_APK (run: gradle :library:assembleDebugAndroidTest)"
  adb_cmd install -r "$APK"
  adb_cmd install -r "$TEST_APK"
  echo "APKs installed. Note: a different signing key will require --replace (which drops pins)."
}

replace_app() {
  echo "WARNING: uninstalling com.indiehost.launcher drops its library and pins." >&2
  adb_cmd uninstall com.indiehost.launcher || true
  install_apks
}

run_dao() {
  local output
  output="$(adb_cmd shell am instrument -w "$TEST_PKG/$TEST_RUNNER" 2>&1 || true)"
  printf '%s\n' "$output"
  if printf '%s\n' "$output" | grep -qE 'OK \(1 test\)'; then
    INSTRUMENTED+=("GameDaoTest=OK (1 test)")
    pass "GameDaoTest reported OK"
  else
    INSTRUMENTED+=("GameDaoTest=FAILED (see console output)")
    fail "GameDaoTest did not report OK; see output above"
  fi
}

push_fixture() {
  local tmp
  tmp="$(mktemp -d)"
  HOST_TMP="$tmp"
  mkdir -p "$tmp/www/js"
  cat > "$tmp/www/index.html" <<'HTML'
<!doctype html>
<html><head><meta charset="utf-8"><title>IndieHost synthetic MV fixture</title></head>
<body><h1>Synthetic MV fixture</h1><p>This is test data, not a game.</p>
<script src="js/rpg_core.js"></script></body></html>
HTML
  cat > "$tmp/www/js/rpg_core.js" <<'JS'
// Synthetic core JS for IndieHost's offline WebView check.
window.indiehostFixtureReady = true;
JS

  adb_cmd shell mkdir -p "$DEVICE_DIR/MVGame/www/js"
  adb_cmd push "$tmp/www/index.html" "$DEVICE_DIR/MVGame/www/index.html" >/dev/null
  adb_cmd push "$tmp/www/js/rpg_core.js" "$DEVICE_DIR/MVGame/www/js/rpg_core.js" >/dev/null
  rm -rf "$tmp"
  HOST_TMP=""
  CREATED_FIXTURE=1
  echo "Synthetic MV fixture pushed to $DEVICE_DIR/MVGame"
  echo "In IndieHost: Settings -> Library -> Add folder -> pick IndieHostDeviceCheck -> open MVGame -> Play."
  echo "Expected (MT-29): fullscreen load, no browser chrome, offline, no game data copied."

  if { adb_cmd shell pm list packages 2>/dev/null || true; } | grep -iq webview; then
    attempt_case MT-29 "synthetic MV fixture pushed; Play check remains manual"
  else
    skip_case MT-29 "no WebView package is installed on this device"
  fi
  skip_case MT-30 "no legal MZ game copy is available to the script on this device; run MT-30 manually with your own copy"
}

launch_app() {
  attempt_case MT-01 "partial: launch intent and crash buffer only; home-role and pin checks remain manual"
  adb_cmd logcat -b crash -c >/dev/null 2>&1 || true
  if adb_cmd shell am start -n com.indiehost.launcher/.MainActivity >/dev/null 2>&1; then
    pass "launch intent accepted"
  else
    fail "launch intent rejected"
    return
  fi
  sleep 6
  local crashes
  crashes="$({ adb_cmd logcat -b crash -d 2>/dev/null || true; } | grep -c 'com.indiehost.launcher' || true)"
  if [ "$crashes" -eq 0 ]; then
    pass "no crash-buffer entries for the launcher"
  else
    fail "$crashes crash-buffer entries for the launcher"
  fi
}

run_perf() {
  echo "=== cold start (record TotalTime; repeat three times for the median) ==="
  adb_cmd shell am force-stop com.indiehost.launcher
  adb_cmd shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME
  echo "=== warm resume (record TotalTime) ==="
  adb_cmd shell input keyevent KEYCODE_HOME
  adb_cmd shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME
  echo "=== idle memory (record PSS) ==="
  adb_cmd shell dumpsys meminfo com.indiehost.launcher | head -30
  skip "NFR-03 Apps readiness: no instrumentation on this device; use screen recording or a temporary log (TESTING.md 4.3)"
  echo "Copy the numbers into COMPATIBILITY.md; do not round a guess into a claim."
}

clean_fixture() {
  adb_cmd shell rm -rf "$DEVICE_DIR" >/dev/null 2>&1 || true
  CLEAN_REQUESTED=1
  CREATED_FIXTURE=0
  echo "Removed $DEVICE_DIR (library rows in IndieHost are untouched)."
}

# --- attestation ------------------------------------------------------------

sha256_file() {
  local file="$1" out
  [ -f "$file" ] || { printf 'absent (%s)\n' "$file"; return 0; }
  if command -v sha256sum >/dev/null 2>&1; then
    out="$(sha256sum "$file" 2>/dev/null || true)"
  elif command -v shasum >/dev/null 2>&1; then
    out="$(shasum -a 256 "$file" 2>/dev/null || true)"
  elif command -v openssl >/dev/null 2>&1; then
    out="$(openssl dgst -sha256 "$file" 2>/dev/null || true)"
    out="${out##* }"
  else
    printf 'unavailable (no sha256sum, shasum or openssl)\n'
    return 0
  fi
  [ -n "$out" ] && printf '%s\n' "${out%% *}" || printf 'unavailable (checksum failed)\n'
}

write_attestation() {
  local exit_code="$1" i
  [ -n "$ATTEST_PATH" ] || return 0
  {
    echo "IndieHost device-check attestation (plain text; no game data)"
    echo "format: 1"
    echo "date_utc: $(date -u '+%Y-%m-%dT%H:%M:%SZ')"
    echo "date_local: $(date '+%Y-%m-%dT%H:%M:%S%z')"
    echo "device_model: $DEV_MODEL"
    echo "device_brand: $DEV_BRAND"
    echo "device_device: $DEV_DEVICE"
    echo "device_product: $DEV_PRODUCT"
    echo "device_fingerprint: $DEV_FINGERPRINT"
    echo "android_release: $DEV_RELEASE"
    echo "android_api: $DEV_SDK"
    echo "device_serial: $DEV_SERIAL"
    echo "kernel: $DEV_KERNEL"
    echo "page_size: $DEV_PAGE_SIZE"
    echo "apk_sha256: $(sha256_file "$APK")"
    echo "test_apk_sha256: $(sha256_file "$TEST_APK")"
    echo "modes: ${MODES[*]:-none}"
    echo "pass: $PASS"
    echo "fail: $FAIL"
    echo "skip: $SKIP"
    echo "exit_code: $exit_code"
    echo "mt_cases_attempted:"
    if [ "${#ATTEMPTED[@]}" -eq 0 ]; then
      echo "  none"
    else
      for i in "${!ATTEMPTED[@]}"; do
        echo "  - ${ATTEMPTED[$i]}"
      done
    fi
    echo "instrumented_tests:"
    if [ "${#INSTRUMENTED[@]}" -eq 0 ]; then
      echo "  none"
    else
      for i in "${!INSTRUMENTED[@]}"; do
        echo "  - ${INSTRUMENTED[$i]}"
      done
    fi
    echo "note: automated checks are not a substitute for the manual MT cases in TESTING.md."
    echo "note: SKIP means not applicable on this device with the reason shown above."
  } > "$ATTEST_PATH" || {
    echo "device_checks: warning: could not write attestation to $ATTEST_PATH" >&2
    return 0
  }
  echo "attestation written to $ATTEST_PATH"
}

# --- finalisation and traps -------------------------------------------------

finalise() {
  local exit_code="$1" final
  FINISHED=1
  restore_all_properties || true
  if [ -n "$HOST_TMP" ]; then
    rm -rf "$HOST_TMP" || true
    HOST_TMP=""
  fi
  if [ "$CREATED_FIXTURE" -eq 1 ] && [ "$CLEAN_REQUESTED" -eq 0 ]; then
    clean_fixture || true
  fi

  final="$exit_code"
  case "$final" in
    0|1|2) ;;
    *) final=2 ;;  # an unexpected shell/tool failure is a device problem
  esac
  if [ "$final" -eq 0 ] && [ "$FAIL" -gt 0 ]; then
    final=1
  fi

  echo "summary: PASS=$PASS FAIL=$FAIL SKIP=$SKIP exit=$final"
  write_attestation "$final" || true
  exit "$final"
}

finish() {
  local rc=$?
  [ "$FINISHED" -eq 0 ] || exit "$rc"   # signal path already finalised
  finalise "$rc"
}

on_signal() {
  echo "device_checks: interrupted; restoring device state" >&2
  [ "$FINISHED" -eq 0 ] || exit 2
  finalise 2
}

trap finish EXIT
trap on_signal INT TERM

# --- argument parsing -------------------------------------------------------

validate_attest_path() {
  [ -n "$ATTEST_PATH" ] || return 0
  [ ! -d "$ATTEST_PATH" ] || die "--attest path is a directory: $ATTEST_PATH"
  local parent
  parent="$(dirname "$ATTEST_PATH")"
  [ -d "$parent" ] || die "--attest parent directory does not exist: $parent"
  [ -w "$parent" ] || die "--attest parent directory is not writable: $parent"
  case "$ATTEST_PATH" in
    /*) ;;
    *) ATTEST_PATH="$PWD/$ATTEST_PATH" ;;
  esac
}

parse_args() {
  local all_args=("$@") i
  # Pre-scan so a usage/device failure still produces the requested attestation.
  for ((i = 0; i < ${#all_args[@]}; i++)); do
    case "${all_args[$i]}" in
      --help|-h) usage; exit 0 ;;
      --attest)
        [ $((i + 1)) -lt "${#all_args[@]}" ] || die "--attest requires a file path"
        ATTEST_PATH="${all_args[$((i + 1))]}"
        ;;
      --attest=*) ATTEST_PATH="${all_args[$i]#--attest=}" ;;
    esac
  done
  validate_attest_path

  while [ "$#" -gt 0 ]; do
    case "$1" in
      --attest) shift 2 ;;          # already captured above
      --attest=*) shift ;;
      --all|--install|--replace|--dao|--fixture|--launch|--perf|--clean)
        MODES+=("$1")
        shift
        ;;
      *) die "unknown option: $1 (try --help)" ;;
    esac
  done
  [ "${#MODES[@]}" -gt 0 ] || MODES=(--all)
}

main() {
  parse_args "$@"
  require_adb
  local arg
  for arg in "${MODES[@]}"; do
    case "$arg" in
      --all)
        install_apks
        run_dao
        push_fixture
        launch_app
        ;;
      --install) install_apks ;;
      --replace) replace_app ;;
      --dao) run_dao ;;
      --fixture) push_fixture ;;
      --launch) launch_app ;;
      --perf) run_perf ;;
      --clean) clean_fixture ;;
    esac
  done
}

main "$@"
