#!/usr/bin/env bash
# index.html 안의 인라인 스크립트가 멀쩡한지 확인합니다.
# APK 빌드는 JS 오류를 잡아 주지 못하므로, AI Coder 가 만든 코드가 문법적으로
# 깨졌는지 먼저 봅니다. (node 가 없으면 건너뜁니다)
set -euo pipefail

python3 - <<'PY'
import pathlib
import re
import sys

path = pathlib.Path("app/src/main/assets/www/index.html")
if not path.exists():
    sys.exit("app/src/main/assets/www/index.html 이 없습니다")

html = path.read_text(encoding="utf-8")
if "</html>" not in html:
    sys.exit("index.html 이 끝까지 닫히지 않았습니다 (잘린 파일일 수 있음)")

m = re.search(r"<script(?![^>]*src)[^>]*>(.*?)</script>", html, re.S)
if not m:
    sys.exit("index.html 안에서 인라인 스크립트를 찾지 못했습니다")

pathlib.Path("/tmp/tinyking-inline.js").write_text(m.group(1), encoding="utf-8")
print("인라인 스크립트 %d자 추출" % len(m.group(1)))
PY

if command -v node >/dev/null 2>&1; then
  node --check /tmp/tinyking-inline.js
  echo "✅ 인라인 스크립트 문법 OK"
else
  echo "node 가 없어 문법 검사를 건너뜁니다."
fi
