#!/usr/bin/env bash
# ci.yml 이 부르는 실행 스크립트. 이벤트에 따라 "AI 코드 수정 + PR" 또는 "Debug APK 빌드"를 합니다.
set -euo pipefail

event="${GITHUB_EVENT_NAME:-push}"
payload="${GITHUB_EVENT_PATH:-}"

should_ai=false
issue_number=""

case "$event" in
  issues)
    if jq -e '.issue.labels[]?.name == "ai-code"' "$payload" >/dev/null 2>&1; then
      should_ai=true
      issue_number=$(jq -r '.issue.number' "$payload")
    fi
    ;;
  issue_comment)
    if jq -e '.issue.pull_request == null and (.comment.body | startswith("/ai"))' "$payload" >/dev/null 2>&1; then
      should_ai=true
      issue_number=$(jq -r '.issue.number' "$payload")
    fi
    ;;
  workflow_dispatch)
    if [ -n "${DISPATCH_ISSUE:-}" ] && [ "${DISPATCH_BUILD_ONLY:-true}" != "true" ]; then
      should_ai=true
      issue_number="${DISPATCH_ISSUE}"
    fi
    ;;
esac

build_apk() {
  chmod +x ./gradlew
  ./gradlew --no-daemon :app:assembleDebug --stacktrace
}

if [ "$should_ai" = true ]; then
  echo "🤖 AI Coder 실행 — 이슈 #${issue_number} (이벤트: ${event})"
  jq -r '.issue.title // ""' "$payload" > /tmp/issue_title.txt
  jq -r '.issue.body // ""' "$payload" > /tmp/issue_body.txt
  jq -r '.comment.body // ""' "$payload" > /tmp/comment_body.txt
  ISSUE_NUMBER="$issue_number" python3 scripts/ai_coder.py
  ISSUE_NUMBER="$issue_number" bash scripts/publish.sh
  echo "✅ AI Coder 완료 — PR에서 빌드가 따로 실행됩니다."
  exit 0
fi

echo "🔨 왕놀이 Debug APK 빌드 (이벤트: ${event})"
build_apk
