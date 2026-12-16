#!/usr/bin/env bash
# AI Coder 결과를 브랜치에 올리고 PR을 만든 뒤 빌드를 트리거합니다.
set -euo pipefail

N="${ISSUE_NUMBER:?ISSUE_NUMBER 가 필요합니다}"

# 러너에 git 사용자 정보가 없어 커밋이 실패하지 않도록 여기서 설정합니다.
git config user.name "gemini-ai-coder[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
TITLE=$(head -c 120 /tmp/issue_title.txt)
SUMMARY=$(cat /tmp/ai_summary.txt)
MODEL=$(cat /tmp/ai_model.txt 2>/dev/null || echo "Gemini")
BRANCH="ai/issue-${N}"

git checkout -B "$BRANCH"
git add -A
if git diff --cached --quiet; then
  echo "커밋할 변경이 없습니다." >&2
  exit 1
fi
git commit -m "ai: #${N} ${TITLE}"
git push -f origin "$BRANCH"

PR_URL=$(gh pr list --head="$BRANCH" --json url --jq '.[0].url // empty')
if [ -z "$PR_URL" ]; then
  printf 'Closes #%s\n\n%s\n' "$N" "$SUMMARY" > /tmp/pr_body.md
  if PR_URL=$(gh pr create --base main --head "$BRANCH" \
      --title "ai: #${N} ${TITLE}" --body-file /tmp/pr_body.md); then
    echo "PR 생성: $PR_URL"
  else
    echo "PR 자동 생성이 막혀 있어 빌드를 직접 트리거합니다." >&2
    PR_URL="(PR 생성 불가 — Actions 설정 확인 필요)"
    gh workflow run ci.yml --ref "$BRANCH" -f build_only=true || true
  fi
fi

printf '🤖 AI 작업 완료 (%s) → %s\n\n요약: %s\n' "$MODEL" "$PR_URL" "$SUMMARY" > /tmp/comment.md
gh issue comment "$N" --body-file /tmp/comment.md || true
echo "완료: $PR_URL"
