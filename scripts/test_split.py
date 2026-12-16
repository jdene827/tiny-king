#!/usr/bin/env python3
"""ai_coder.py 의 조각 분할·이어 붙이기 로직만 시험합니다 (네트워크 호출 없음).

사용: cd tiny-king && python3 scripts/test_split.py
"""
import os
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
os.chdir(ROOT)

# ai_coder.py 는 import 만 해도 실제 실행부(모델 호출)가 돌아간다.
# "실행" 표시 앞부분만 잘라 exec 하면 함수 정의·소스 수집까지만 수행한다.
source = (ROOT / "scripts/ai_coder.py").read_text(encoding="utf-8")
marker = "# --------------------------------------------------------------------------- 실행"
head = source.split(marker)[0]
assert head != source, "실행 표시를 찾지 못했습니다"

pathlib.Path("/tmp/issue_title.txt").write_text("[0.1.8] test", encoding="utf-8")
pathlib.Path("/tmp/issue_body.txt").write_text("test body", encoding="utf-8")
pathlib.Path("/tmp/comment_body.txt").write_text("/ai", encoding="utf-8")
os.environ.setdefault("ISSUE_NUMBER", "18")

namespace = {"__name__": "ai_coder_test", "__file__": str(ROOT / "scripts/ai_coder.py")}
exec(compile(head, "ai_coder.py", "exec"), namespace)

split_ranges = namespace["split_ranges"]
normalize_part = namespace["normalize_part"]
assemble_parts = namespace["assemble_parts"]
looks_like_full_file = namespace["looks_like_full_file"]
build_prompt = namespace["build_prompt"]
PartMismatch = namespace["PartMismatch"]
sources = namespace["sources"]
game_text = namespace["game_text"]
game_lines = namespace["game_lines"]
ranges = namespace["ranges"]
GAME_FILE = namespace["GAME_FILE"]

failures = []


def check(name, ok, detail=""):
    print(("  OK   " if ok else "  FAIL ") + name + ((" — " + detail) if detail else ""))
    if not ok:
        failures.append(name)


print("파일: %d행 / %d자, 조각: %s" % (len(game_lines), len(game_text), ranges))

# 1) 범위가 빈틈·겹침 없이 파일 전체를 덮는가
check("범위 시작 1행", ranges[0][0] == 1)
check("범위 끝 마지막 행", ranges[-1][1] == len(game_lines))
contiguous = all(ranges[i + 1][0] == ranges[i][1] + 1 for i in range(len(ranges) - 1))
check("범위가 서로 붙어 있음", contiguous)
sizes = [len("\n".join(game_lines[a - 1:b])) for a, b in ranges]
check("조각 크기 <= SPLIT_MAX_CHARS", all(s <= namespace["SPLIT_MAX_CHARS"] for s in sizes),
      str(sizes))

# 2) 원본을 그대로 돌려주면 이어 붙인 결과가 원본과 같은가 (경계 빈 줄만 빠짐)
parts = []
for a, b in ranges:
    parts.append(normalize_part("\n".join(game_lines[a - 1:b]), "\n".join(game_lines[a - 1:b]),
                                set(), set(), 1, len(ranges)))
assembled = assemble_parts(game_text, parts)
old_nonblank = [line for line in game_text.split("\n") if line.strip()]
new_nonblank = [line for line in assembled.split("\n") if line.strip()]
check("빈 줄 제외 내용 동일", old_nonblank == new_nonblank,
      "원본 %d행 / 결과 %d행(비어있지 않은 줄 %d/%d)" % (
          len(game_text.split("\n")), len(assembled.split("\n")),
          len(old_nonblank), len(new_nonblank)))

# 3) 앞 조각 꼬리를 겹쳐 보내면 잘라 내는가
a, b = ranges[1]
prev_tail = set(line.strip() for line in game_lines[max(0, a - 10):a - 1] if line.strip())
overlap = "\n".join(list(prev_tail)[:3]) + "\n" + "\n".join(game_lines[a - 1:b])
clean = normalize_part(overlap, "\n".join(game_lines[a - 1:b]), prev_tail, set(), 2, len(ranges))
check("겹친 앞부분 제거", clean.split("\n")[0].strip() ==
      next(line.strip() for line in game_lines[a - 1:b] if line.strip()))

# 4) 마지막 줄이 빠진 응답은 거부하는가
seg = "\n".join(game_lines[a - 1:b]).split("\n")
try:
    normalize_part("\n".join(seg[:-1] if seg[-1].strip() else seg[:-2]),
                   "\n".join(game_lines[a - 1:b]), set(), set(), 2, len(ranges))
    check("꼬리 누락 거부", False, "예외가 나지 않았습니다")
except PartMismatch:
    check("꼬리 누락 거부", True)

# 5) 첫 줄이 바뀐 응답은 거부하는가
try:
    normalize_part("XXX 잘못된 시작\n" + "\n".join(seg[1:]), "\n".join(game_lines[a - 1:b]),
                   set(), set(), 2, len(ranges))
    check("머리 바뀐 응답 거부", False, "예외가 나지 않았습니다")
except PartMismatch:
    check("머리 바뀐 응답 거부", True)

# 6) 조각 대신 전체 파일을 보낸 경우를 알아보는가
check("전체 파일 감지", looks_like_full_file(game_text, len("\n".join(game_lines[a - 1:b]))))
check("조각을 전체 파일로 오인하지 않음", not looks_like_full_file("\n".join(seg), len("\n".join(seg))))

# 7) 조각 프롬프트가 형식을 갖추고 크기가 적당한가
seg_text = "\n".join(game_lines[ranges[0][0] - 1:ranges[0][1]])
seg_lines = seg_text.split("\n")
part = {
    "no": 1, "total": len(ranges), "start": ranges[0][0], "end": ranges[0][1],
    "text": seg_text,
    "first": next((line.strip() for line in seg_lines if line.strip()), "")[:100],
    "last": next((line.strip() for line in reversed(seg_lines) if line.strip()), "")[:100],
}
prompt = build_prompt(sources, part=part)
check("프롬프트에 PART 표시", "<<<PART 1 ORIGINAL>>>" in prompt and "<<<END PART 1 ORIGINAL>>>" in prompt)
check("프롬프트에 part 스키마", '"part": 1' in prompt and '"content":' in prompt)
check("프롬프트에 전체 파일 스키마 없음", '"files": [' not in prompt)
check("프롬프트 크기 100만자 미만", len(prompt) < 1_000_000, "%d자" % len(prompt))

# 8) 경계에 걸친 기존 코드가 빠지지 않았는지 보는 검사
try:
    assemble_parts(game_text, [p for p in parts[:-1]])
    check("마지막 조각 누락 감지", False, "예외가 나지 않았습니다")
except Exception:
    check("마지막 조각 누락 감지", True)

print()
if failures:
    print("실패 %d건: %s" % (len(failures), ", ".join(failures)))
    sys.exit(1)
print("모든 시험 통과")
