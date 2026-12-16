# 왕놀이 (Tiny King)

왕이 되어 도시 하나를 직접 통치하는 3D 샌드박스 게임입니다.
세율을 올려 금고를 채우고, 부서장을 임명하고, 이웃 왕국과 교역하거나 전쟁합니다.
**엔딩은 없습니다** — 밖에서 쳐들어와 왕국이 무너질 때만 판이 끝나고, 새 종족으로 다시 시작합니다.

- 안드로이드 앱: 전체 화면 WebView 하나 (`MainActivity.kt`)
- 게임 본체: `app/src/main/assets/www/index.html` — Three.js 단일 파일
- 3D 에셋: `app/src/main/assets/www/models/*.glb` — `jdene827/god-watch` 에서 가져온 15종 그대로
- `versionCode 1`, `versionName 0.1.0`, `applicationId com.jdene.tinyking`, `minSdk 24`, `targetSdk 35`
- 앱 이름: **Tiny King** (한국어 기기에서는 `왕놀이`)

## 지금 상태 — 0.1.0 (세팅)

이 저장소는 `god-watch` 의 **껍데기와 3D 에셋만 옮겨 온** 상태입니다.

| 항목 | 내용 |
| --- | --- |
| 앱 껍데기 | god-watch 0.1.8 의 크래시 대응(전체화면·try/catch·`last_crash.txt` 화면 표시)을 그대로 가져왔습니다 |
| 3D 에셋 | 종족 8종 + 마을·건물 7종, 총 15개 `.glb` (약 3.3MB) |
| 현재 화면 | 마당에 성·집·상점·풍차·나무·다리·양과 8종족을 세워 두고, 드래그 회전·두 손가락 확대·탭으로 이름 보기. 에셋이 이 앱에서 정상 로드되는지 확인하는 자리 표시자입니다 |
| CI | `.github/workflows/ci.yml` — push/PR 마다 Debug APK 빌드, 이슈에 `ai-code` 라벨 또는 `/ai` 코멘트로 AI Coder 실행 (아티팩트 보관 3일) |
| 다음 | 통치 루프(1턴=1일, 분기 결산)·지표 5개·부서 4개·세율·포상·전쟁·동맹·교역·멸망 후 재시작 |

확정된 1차 기획(종족 확률, 부서, 엔딩 없음, 멸망·재시작, 강국 핸디캡)은 `SPEC.md` 에 정리해 두었습니다.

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
app/src/main/assets/www/index.html                     게임 본체 (단일 파일)
app/src/main/assets/www/models/*.glb                   3D 에셋 15종
app/src/main/assets/www/vendor/                        three.min.js · GLTFLoader (불가침)
scripts/ai_coder.py                                    이슈 → 코드 수정 (Gemini)
scripts/ci.sh                                          이벤트 분기 (AI Coder / APK 빌드)
scripts/check_web.sh                                   index.html 인라인 스크립트 문법 검사
scripts/smoke_launch.sh                                에뮬레이터 실행 검증
docs/ci.yml, docs/launch-smoke.yml                     워크플로 원문
SPEC.md                                                게임 규칙·개발 규칙
```

## 참고

- 이 저장소는 `jdene827/god-watch`(신 관전)에서 갈라져 나왔습니다. 신 관전은 보류 상태로 그대로 남아 있습니다.
- god-watch 의 GitHub Secrets 는 저장소별이라 **복사되지 않습니다.** 위 시크릿을 이 저장소에 다시 등록해야 AI Coder 가 돕니다.
