# ⚽ 손흥민 · 이강인 위젯 (Android)

손흥민(LAFC · MLS)과 이강인(아틀레티코 마드리드 · 라리가)의 **다음 경기 일시·상대**와 **최신 뉴스 헤드라인**을 홈 화면 위젯과 앱에서 보여 주는 안드로이드 앱입니다. 모든 경기 시간은 **한국시간(Asia/Seoul)** 으로 표시합니다.

## 받아서 설치하기

1. 릴리스에서 APK를 내려받습니다.
   - 고정 주소: `https://github.com/sukwon-suh/son-lee-widget/releases/latest/download/son-lee-widget-debug.apk`
2. 폰에서 APK를 열어 설치합니다. (출처를 알 수 없는 앱 설치 허용이 필요할 수 있습니다.)
   - **이전 빌드를 설치한 적이 있다면 먼저 삭제**한 뒤 설치하세요. 무료 GitHub Actions 러너는 실행마다 새 디버그 서명 키를 만들기 때문에 덮어쓰기 설치가 서명 불일치로 거부됩니다.
3. 홈 화면을 길게 눌러 **위젯 → [손흥민 · 이강인]** 을 골라 4x2 카드를 놓습니다.
4. 위젯의 ↻ 버튼은 즉시 갱신, 카드를 탭하면 앱이 열리면서 새로고침됩니다. 앱의 **새로고침** 버튼으로도 갱신할 수 있습니다.

## 기능

- **홈 화면 위젯 (4x2, 크기 조절 가능 · Jetpack Glance)**
  - 헤더: `⚽ 손흥민 · 이강인` + 마지막 갱신 시각 + 새로고침 버튼
  - 선수별: 소속팀·리그 순위, 다음 경기 일시(KST)와 상대, 최신 뉴스 헤드라인 1줄
  - 예정된 경기가 없으면 가장 최근 경기 결과(스코어)를 보여 줍니다.
  - 탭: 카드 전체 → 앱 실행(즉시 갱신), ↻ → 위젯에서 바로 새로고침
- **앱 화면**
  - 같은 정보 + 선수별 뉴스 3건(탭하면 브라우저로 열림)
  - 수동 새로고침 버튼, 위젯 추가 안내
- **자동 갱신**
  - `WorkManager`로 2시간마다 백그라운드 갱신
  - 마지막 데이터는 기기에 저장되어 네트워크가 없어도 이전 정보를 보여 줍니다.
- **안전장치**
  - Glance 컴포지션이 실패해도 `onCompositionError`에서 텍스트 전용 폴백 레이아웃을 그립니다. (홈 화면의 "콘텐츠를 표시할 수 없습니다" 방지)
  - `ActionCallback`은 R8/ProGuard keep 규칙으로 보호됩니다.

## 데이터 출처

| 항목 | 출처 |
| --- | --- |
| 경기 일정·결과·순위 | ESPN 공개 API `https://site.api.espn.com/apis/site/v2/sports/soccer/{league}/teams/{teamId}` |
| 뉴스 | Google News RSS (한국어, `손흥민` / `이강인`) |

- 손흥민: `usa.1` 리그, 팀 ID `18966` (LAFC)
- 이강인: `esp.1` 리그, 팀 ID `1068` (Atlético Madrid)

다음 경기는 팀 응답의 `nextEvent`, 최근 결과는 `/schedule`의 완료된 경기에서 읽습니다. 이 프로젝트는 ESPN·Google과 무관한 비공식 앱이며, 데이터 형식이 바뀌면 표시가 비어 있을 수 있습니다.

## 빌드

로컬에 JDK 17과 Android SDK가 필요합니다.

```bash
gradle :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
```

Gradle Wrapper는 저장소에 포함하지 않았습니다. CI에서는 `gradle/actions/setup-gradle@v4`가 Gradle 8.9를 설치해 빌드합니다. 로컬에서 wrapper를 쓰려면 `gradle wrapper --gradle-version 8.9`로 생성하세요.

## 자동 빌드

`.github/workflows/build-apk.yml`

- `main` 브랜치에 푸시하거나 수동 실행(`workflow_dispatch`)하면 `ubuntu-latest` + JDK 17 + Gradle 8.9로 `assembleDebug`를 수행합니다.
- 빌드 결과는 **Artifact**(30일 보관)와 **GitHub Release**(`v1.0.<run_number>` 태그, 최신 릴리스 고정 주소) 두 곳에 올라갑니다.

## 구조

```
app/src/main/java/com/sukwon/sonleewidget/
├── MainActivity.kt              # 앱 화면 (위젯 탭 시 강제 갱신)
├── SonLeeApp.kt                 # 주기 갱신 예약
├── data/
│   ├── EspnClient.kt            # ESPN 일정/결과 파싱
│   ├── NewsClient.kt            # Google News RSS 파싱
│   ├── FeedRepository.kt        # 두 선수 동시 수집
│   ├── FeedCache.kt             # SharedPreferences 캐시
│   ├── Display.kt               # KST 포매팅
│   ├── KoreanNames.kt           # 구단 한글 표기
│   └── Models.kt
├── widget/
│   └── SonLeeGlanceWidget.kt    # GlanceAppWidget + Receiver + RefreshAction
└── work/                        # WorkManager 갱신 작업
```

## 설정

- 패키지: `com.sukwon.sonleewidget`
- `minSdk 26` / `targetSdk 35` / Kotlin + Gradle KTS
- 위젯: `androidx.glance:glance-appwidget:1.1.1` (Kotlin Compose 플러그인 2.0.21)
