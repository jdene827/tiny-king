# SPEC — 왕놀이 (Tiny King)

플레이어가 **왕**이 되어 도시 하나를 직접 통치하는 3D 샌드박스. 신 관전(God Watch)과 달리
플레이어가 매 턴 개입합니다. 이 문서는 AI Coder(그리고 사람)가 지켜야 하는 규칙입니다.

## 한 줄 정의

로우폴리 섬의 성 하나에서 왕이 되어 세율·포상·부서장·전쟁·동맹·교역으로 도시를 굴립니다.
**엔딩은 없습니다.** 밖에서 쳐들어와 왕국이 무너질 때만 판이 끝나고, 새 종족으로 다시 시작합니다.

## 구성

| 파일 | 역할 |
| --- | --- |
| `app/src/main/java/com/jdene/tinyking/MainActivity.kt` | 전체 화면 WebView 하나. assets를 `https://appassets.androidplatform.net` 으로 제공(WebViewAssetLoader), 몰입형 전체화면, 뒤로가기/저장 훅 호출 |
| `app/src/main/assets/www/index.html` | 게임 본체. **단일 파일** Three.js 왕놀이 (HTML+CSS+JS) |
| `app/src/main/assets/www/models/*.glb` | god-watch 에서 가져온 3D 에셋 15종 (아래 목록) |
| `app/src/main/assets/www/vendor/three.min.js` | Three.js r160 배포본. **읽지도 고치지도 않습니다.** |
| `app/src/main/assets/www/vendor/GLTFLoader.r160.js` | GLTFLoader (전역 `THREE.GLTFLoader`). **불가침** |
| `scripts/` | CI·AI Coder 스크립트 |
| `docs/ci.yml`, `docs/launch-smoke.yml` | 워크플로 원문. `.github/workflows/` 로 그대로 옮겨 설치 |

## 바꾸면 안 되는 것

1. **의존성·권한 금지** — Gradle 의존성, 라이브러리, Android 권한을 추가하지 않습니다.
2. **`vendor/` 불가침** — three.min.js / GLTFLoader 를 수정·삭제·교체하지 않습니다. CDN 스크립트 태그도 추가하지 않습니다.
3. **index.html 단일 파일 유지** — 새 JS/CSS 파일, import, 번들러를 만들지 않습니다.
4. **에셋 추가 금지** — 새 `.glb`·텍스처를 넣지 않습니다. 아래 15종을 그대로 씁니다.
5. **WebView 계약**
   - `window.tinykingBack()` — 시트/팝업을 닫았으면 `true`, 아니면 `false` (앱 종료 허용).
   - `window.tinykingSave()` — 지금 상태를 저장.
   - `window.__tinyking` — 디버깅용 상태 훅.
6. **패키지/버전** — `applicationId = com.jdene.tinyking`, `minSdk 24`, `targetSdk 35` 유지.
   `versionCode`/`versionName` 은 사람이 올립니다 (AI는 손대지 않음).
7. **ES2017 문법** — 옵셔널 체이닝(`?.`), 객체 전개(`{...a}`), 클래스 필드 금지. CI가 `node --check` 로 검사합니다.

## 한국어 문장 규칙

조사를 변수 이름 뒤에 직접 붙이지 말고 `J()` 로 처리합니다. (신 관전 프로토타입에서 조사가 깨진 적이 있습니다)

```js
J(word, '이/가')   // 받침 있으면 이, 없으면 가
J(word, '을/를')
J(word, '은/는')
J(word, '과/와')
J(word, '으로/로')  // 받침 없음·ㄹ받침은 로, 그 외는 으로
```

## 게임 규칙 (1차 기획 확정 · 2026-12-16)

### 시작
- **일반 종족 5종 — 직접 선택**: 인간 · 엘프 · 드워프 · 수인 · 오크
- **랜덤 선택**: 90% 확률로 일반 종족(각 18%), **10% 확률로 유니크 종족**
  - 정령 4% · 기계 4% · 용혈 2% — 장점이 큰 만큼 약점도 뚜렷하게 설계합니다.

### 턴
- **1턴 = 1일**: 아침 부서장 보고 → 왕의 결정 → 낮 변화 → 저녁 요약
- **28일마다 분기 결산**과 큰 사건(전쟁 선포, 흉년, 사절 도착 등)

### 지표 5개
- **금고 · 식량 · 민심 · 병력 · 명성**
- 민심 0 → 반란, 병력 0 → 침공, 금고 마이너스 → 부서 마비(임금 체불)

### 부서 4개
- **재무 · 군사 · 외교 · 내정건축**, 부서마다 **부서장** 지정
- 후보 3명 중 임명·교체, **충성도가 낮으면 횡령·배신**

### 왕이 하는 일
- **세율 4단계** 조정 (금고 ↔ 민심 트레이드오프)
- **포상** (금·작위·면세 — 충성도와 민심)
- **전쟁 · 동맹 · 교역** — 이웃 AI 왕국 3곳과, 전투는 자동 전투 리포트로 결과만 보여 줍니다.

### 끝과 다시 시작
- **엔딩 없음 — 무한 통치.**
- 외부 세력의 침공으로 왕국이 무너지면 그 판은 끝나고, **새 종족을 랜덤 배정해 처음부터** 다시 시작합니다.
- **강해질수록 핸디캡**: 강국이 독주하지 않도록 왕국이 커질수록 유지비·반발·주변국 견제가 커집니다.
- **신규 진입자 기회**: 초기 보호 구간과 약소국 보너스(언더독)를 두고, 필요하면 시즌제 리셋을 씁니다.

### 1차 MVP 범위
- 안드로이드 **싱글 플레이** (WebView + Three.js), `localStorage` 자동 저장
- 수익화: AdMob(보상형·배너) — 광고 단위는 이 앱 것을 따로 등록해야 합니다.
- 온라인(멀티·비동기 왕국)은 2차.

## 3D 에셋 (god-watch 에서 복사)

| 종류 | 파일 |
| --- | --- |
| 종족 8종 | `human`, `elf`, `dwarf`, `beastfolk`, `orc`, `spirit`, `machine`, `dragonkin` |
| 마을·건물 7종 | `castle`, `house`, `shop`, `windmill`, `tree`, `bridge`, `sheep` |

## 현황

- **0.1.0** — god-watch 껍데기·에셋·CI를 옮겨 온 **세팅 단계**입니다.
  `index.html` 은 에셋이 열리는지 확인하는 자리 표시자(마당에 15종 배치, 드래그 회전, 탭 이름 보기)이고,
  통치 루프·부서·세율 같은 본체는 이 SPEC 을 기준으로 다음 이슈에서 채웁니다.
