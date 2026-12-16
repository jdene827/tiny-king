#!/usr/bin/env bash
# 에뮬레이터에서 앱을 실제로 켜서 "켜지고 3D 화면까지 뜨는지"를 확인합니다.
# 0.1.0 이 기기에서 켜자마자 종료된 뒤로, 빌드 성공만으로 끝내지 않기 위한 검증입니다.
#
# 결과물
#   smoke/logcat.txt      — 실행 구간 logcat (크래시 스택 포함)
#   smoke/screenshot.png  — 실행 후 화면
# 종료 코드 0 = 정상 실행, 그 외 = 실패(사유를 stdout 에 남김)
set -uo pipefail

PKG="com.jdene.tinyking"
ACTIVITY="$PKG/.MainActivity"
OUT_DIR="smoke"
FAIL=0

mkdir -p "$OUT_DIR"

APK="$(ls app/build/outputs/apk/debug/*.apk 2>/dev/null | head -1)"
if [ -z "${APK:-}" ]; then
  echo "❌ Debug APK 를 찾지 못했습니다."
  exit 1
fi
echo "APK: $APK"

adb wait-for-device
echo "boot_completed=$(adb shell getprop sys.boot_completed | tr -d '\r')"

if ! adb install -r -t "$APK"; then
  echo "❌ APK 설치 실패 (서명·minSdk·ABI 문제)"
  exit 1
fi

# 이전 로그를 지워 이번 실행만 봅니다.
adb logcat -c || true
adb shell am force-stop "$PKG" || true

echo "--- 앱 실행 ---"
adb shell am start -W -n "$ACTIVITY" || true

# 최대 60초: 프로세스가 살아 있는지 + 웹 화면이 준비됐는지
READY=0
for _ in $(seq 1 30); do
  sleep 2
  if adb logcat -d 2>/dev/null | grep -q "tinyking:ready"; then READY=1; break; fi
  if ! adb shell pidof "$PKG" >/dev/null 2>&1; then break; fi
done

PID="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r')"
adb logcat -d > "$OUT_DIR/logcat.txt" 2>/dev/null || true
adb logcat -d -b crash > "$OUT_DIR/crash.txt" 2>/dev/null || true
adb exec-out screencap -p > "$OUT_DIR/screenshot.png" 2>/dev/null || true

echo "--- 결과 ---"
echo "pid=$PID"
echo "web_ready=$READY"
echo "crash_buffer_bytes=$(wc -c < "$OUT_DIR/crash.txt" 2>/dev/null || echo 0)"

if grep -q "FATAL EXCEPTION" "$OUT_DIR/logcat.txt" 2>/dev/null; then
  echo "❌ FATAL EXCEPTION 발생:"
  grep -A 60 "FATAL EXCEPTION" "$OUT_DIR/logcat.txt" | head -80
  FAIL=1
fi

if [ -s "$OUT_DIR/crash.txt" ]; then
  echo "❌ 시스템 크래시 버퍼에 기록이 있습니다:"
  head -60 "$OUT_DIR/crash.txt"
  FAIL=1
fi

if [ -z "$PID" ]; then
  echo "❌ 앱 프로세스가 살아 있지 않습니다(실행 직후 종료)."
  FAIL=1
fi

if grep -q "tinyking:fatal" "$OUT_DIR/logcat.txt" 2>/dev/null; then
  echo "❌ 웹 화면이 오류로 멈췄습니다:"
  grep "tinyking:fatal" "$OUT_DIR/logcat.txt" | head -10
  FAIL=1
fi

if [ "$READY" != "1" ]; then
  echo "❌ 웹 화면(tinyking:ready)이 60초 안에 뜨지 않았습니다."
  echo "(TinyKing 로그 마지막 20줄)"
  grep "TinyKing" "$OUT_DIR/logcat.txt" 2>/dev/null | tail -20
  FAIL=1
fi

if [ "$FAIL" = "0" ]; then
  echo "✅ 실행 검증 통과 — 앱이 살아 있고 3D 화면이 준비됐습니다."
fi
exit "$FAIL"
