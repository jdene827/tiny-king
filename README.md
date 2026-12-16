# 왕놀이 (Tiny King)

왕이 되어 도시 하나를 직접 통치하는 3D 샌드박스 게임입니다.
세율을 올려 금고를 채우고, 부서장을 임명하고, 이웃 왕국과 교역하거나 전쟁합니다.
**엔딩은 없습니다** — 밖에서 쳐들어와 왕국이 무너질 때만 판이 끝나고, 새 종족으로 다시 시작합니다.

- 안드로이드 앱: 전체 화면 WebView 하나 (`MainActivity.kt`)
- 게임 본체: `app/src/main/assets/www/index.html` — Three.js 단일 파일
- 3D 에셋: `app/src/main/assets/www/models/*.glb` — `jdene827/god-watch` 에서 가져온 15종 그대로
- `versionCode 1`, `versionName 0.1.0`, `applicationId com.jdene.tinyking`, `minSdk 24`, `targetSdk 35`
- 앱 이름: **Tiny King** (한국어 기기에서는 `왕놀이`)

## 지금 상태 — 0.2.0-mvp (1차 MVP 본체 완료)

| 항목 | 내용 |
| --- | --- |
| 앱 껍데기 | god-watch 0.1.8 기반 전체화면·WebViewAssetLoader·양방향 생명주기 및 뒤로가기 처리 |
| 3D 에셋 | 종족 8종 + 마을·건물 7종, 총 15개 `.glb` (추가 에셋 없이 100% 재사용) |
| 현재 화면 | 종족 선택(일반 5종 + 유니크 3종 확률표 공개 및 무료 재도전), 왕 이름 입력, 3D 왕국 성+발전도(D1~10) 비례 마을 확장, 밤낮 조명 전환, 상단 HUD(5종 지표·일/주/분기·D/S/위협도), 일일 아침 안건 카드 및 4대 부서(재무·군사·외교·내정), 3개 이웃 AI 왕국 외교·전쟁, 위협 침공 예고 및 전투 리포트, 멸망(함락·반란·파산) 시 연대기 기록 및 무한 재시작 |
| CI | `.github/workflows/ci.yml` — push/PR 마다 Web 문법 검사(`scripts/check_web.sh`) 및 Debug APK 빌드 |

## 만드는 방법 — 폰에 바로 설치 (Debug APK)

1. 저장소 **Actions** 탭 → 가장 최근 성공한 실행 → 아래 **Artifacts** 의 `tiny-king-debug-apk` 다운로드
2. 압축을 풀면 `app-debug.apk` → 폰으로 옮겨 설치 (출처를 알 수 없는 앱 허용 필요)
3. 기존 설치 위에 덮어 설치됩니다 (저장소에 고정 디버그 키 `app/debug.keystore` 포함)

## AI Coder (이슈로 코드 수정 시키기)

- 이슈에 `ai-code` 라벨을 붙이거나, 이슈에 `/ai ...` 코멘트를 남기면 `.github/workflows/ci.yml` 이
  `scripts/ai_coder.py` 로 코드를 고쳐 `ai/issue-N` 브랜치와 PR 을 만듭니다.
- 필요한 시크릿: **`GEMINI_API_KEY`** (필수), 선택적으로 `OPENROUTER_API_KEY`·`GROQ_API_KEY`·`NVIDIA_API_KEY`·
  `AI_FALLBACK_*` (Gemini 가 막힐 때 보조).
- 저장소 Settings → Actions → General → Workflow permissions 에서
  **Read and write permissions** 와 **Allow GitHub Actions to create and approve pull requests** 를 켜야 PR 이 만들어집니다.

## 파일 구조

```
app/src/main/java/com/jdene/tinyking/MainActivity.kt   전체 화면 WebView
app/src/main/assets/www/index.html                     게임 본체 (단일 파일 Three.js + UI)
app/src/main/assets/www/models/*.glb                   3D 에셋 15종
app/src/main/assets/www/vendor/                        three.min.js · GLTFLoader (불가침)
scripts/ai_coder.py                                    이슈 → 코드 수정 (Gemini)
scripts/ci.sh                                          이벤트 분기 (AI Coder / APK 빌드)
scripts/check_web.sh                                   index.html 인라인 스크립트 문법 검사
scripts/smoke_launch.sh                                에뮬레이터 실행 검증
docs/ci.yml, docs/launch-smoke.yml                     워크플로 원문
SPEC.md                                                게임 규칙·개발 규칙
```
