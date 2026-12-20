# 왕놀이 (Tiny King)

왕이 되어 도시 하나를 직접 통치하는 3D 샌드박스 게임입니다.
세율을 올려 금고를 채우고, 부서장을 임명하고, 이웃 왕국과 교역하거나 전쟁합니다.
**엔딩은 없습니다** — 밖에서 쳐들어와 왕국이 무너질 때만 판이 끝나고, 새 종족으로 다시 시작합니다.

- 안드로이드 앱: 전체 화면 WebView 하나 (`MainActivity.kt`)
- 게임 본체: `app/src/main/assets/www/index.html` — Three.js 단일 파일
- 3D 에셋: `app/src/main/assets/www/models/*.glb` — `jdene827/god-watch` 에서 가져온 15종 그대로
- `versionCode 4`, `versionName 0.2.4`, `applicationId com.jdene.tinyking`, `minSdk 24`, `targetSdk 36`
- 앱 이름: **Tiny King** (한국어 기기에서는 `왕놀이`)

## 지금 상태 — 0.2.4 (사절·행군·컷신·마을 확장)

| 항목 | 내용 |
| --- | --- |
| 앱 껍데기 | god-watch 0.1.8 기반 전체화면·WebViewAssetLoader·양방향 생명주기 및 뒤로가기 처리 |
| 3D 에셋 | 종족 8종 + 마을·건물 7종, 총 15개 `.glb` (추가 에셋 없이 100% 재사용) |
| 현재 화면 | 종족 선택(일반 5종 직접 선택 + 유니크 3종은 잠금: 랜덤 추첨 시에만 정령 4%·기계 4%·용혈 2% = 10% 확률로 등장), 왕 이름 입력, 3D 왕국 성+발전도(D1~10) 비례 마을 확장, 밤낮 조명 전환, 상단 HUD(5종 지표·일/주/분기·D/S/위협도), 일일 아침 안건 카드 및 4대 부서(재무·군사·외교·내정), 3개 이웃 AI 왕국 외교·전쟁, 위협 침공 예고 및 전투 리포트, 멸망(함락·반란·파산) 시 연대기 기록 및 무한 재시작 |
| 0.2.4 추가 | **하루 마감 전용 턴 진행**(정지/×1/×2 속도 조절 제거) · **사절 거리 이동**(이웃 왕국 거리 2~5일, 도착 시 관계·병력·위협·성향으로 `수락/거절/역제안` 응답, 역제안 수락/거절) · **전쟁 행군 D-day**(거리만큼 행군 후 전투, 타임라인 배지) · **DOM 컷신**(동맹 체결·방어/원정 전투, 깃발·먼지·연기·아이콘만, `건너뛰기`·모션 줄임, 화면 흔들림 ≤ 초당 3회) · **하루 마감 요약 카드**(인구·수입·지표·이웃 관계 변동·다음 날 미리보기·역제안·분기 결산) · **오늘의 왕명**(D1~D3 체크리스트 3개 → D4+ 선택 과제 1개) · **주민 탭 대화**(상태 인지 대사·선택지, 거절 벌점 없음) · **발전도 D1→D10 마을 확장**(포석 길·화단·등불·성벽·분수·망루·광장·시장 천막·왕실 기념비, InstancedMesh 공유 재질) · **FPS 자동 가드**(느리면 구름·연기→나무 흔들림·파티클→그림자 512 순 단계 저하) · **멱등 저장**(정산 직후 저장, 새로고침해도 날짜·보상 재적용 없음, 요약만 재표시) |
| 0.2.2 수정 | 버전 표기 통일(`versionCode 2`·`0.2.2`), `targetSdk 36`, 릴리스 서명 안전화(디버그 키 fallback 제거), `INTERNET` 권한 제거, 신규 보호 4분기(112일) 해제 즉사 방지(파산 카운트 미누적·종료 7일 전 예고·위협 상한 30·종료 완충·소요 사태), 침공 병력 공식 완화(발전도·성벽·동맹 반영), 유니크 종족 카드 잠금 |
| 0.2.3 추가 | 살아있는 마을 — 선택 종족 `.glb`로 걷고 멈추고 둘러보는 주민(발전도 D에 따라 4~10명, 웨이포인트 순찰·통통 튀는 걸음·장애물 회피), 초원을 거니는 양( D1부터 2마리, 풀 뜯기), 성 앞을 거니는 왕(호흡·좌우 이동), 흘러가는 구름, 굴뚝 연기, 나무 바람 흔들림, 풍차 꼭대기 깃발. 시작 화면·일시정지·모달 뒤에서도 마을이 계속 움직임 |
| CI | `.github/workflows/ci.yml` — push/PR 마다 Web 문법 검사(`scripts/check_web.sh`) 및 Debug APK 빌드 |

## 만드는 방법 — 폰에 바로 설치 (Debug APK)

1. 저장소 **Actions** 탭 → 가장 최근 성공한 실행 → 아래 **Artifacts** 의 `tiny-king-debug-apk` 다운로드
2. 압축을 풀면 `app-debug.apk` → 폰으로 옮겨 설치 (출처를 알 수 없는 앱 허용 필요)
3. 기존 설치 위에 덮어 설치됩니다 (저장소에 고정 디버그 키 `app/debug.keystore` 포함 — 0.2.1과 같은 인증서)

> **서명 규칙**: `debug` 빌드는 위 고정 디버그 키로 서명합니다. `release` 빌드는 `keystore.properties`(로컬 전용, 커밋 금지)가 있을 때만 그 키로 서명하고, 없으면 `app/debug.keystore` 로 조용히 대체하지 않고 서명 없이 생성됩니다.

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
docs/0.2.4-conflict-rules.md                          0.2.4 하루 마감 처리 순서·충돌 규칙표( R1~R6 )
SPEC.md                                                게임 규칙·개발 규칙
```
