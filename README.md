# 운수좋은날 (Unsujoeunnal)

부서 단위 사다리게임·당첨 기록·랭킹을 제공하는 Android 앱입니다.

## 진행 상태 (2026-08-07)

- [x] Android Studio / Compose 프로젝트 초기 생성 (`com.dept.unsujoeunnal`)
- [x] 패키지 구조·테마·Navigation 스켈레톤·스텁 화면 세팅
- [x] Gradle 의존성 (Compose / DataStore / ZXing / Glance / WindowSizeClass)
- [x] Firebase 연동 (BOM / Auth / Firestore, `google-services` 플러그인)
- [x] WBS 3 Gradle 의존성 점검 완료 (#003)
- [x] OnboardingScreen UI (3분기 선택/생성/참여) (#004)
- [x] 그룹 생성·참여·QR (#005~#007)
- [x] 부서원 관리·키정책·50명 제한·AdminGuard (#008~#011)
- [x] ParticipantSelectScreen 다중선택 (#012)
- [x] 게임 진행 플로우 전체 (#013~#020)
- [x] 관리자 이관·승계 (#021~#022)
- [x] 랭킹·통계·일별 기록 (#023~#027)
- [x] 홈 화면 위젯 Glance 3종 (#028~#030)
- [x] 댓글·금칙어 1차 필터 (#031~#032)
- [x] 법적고지·매뉴얼·OSS·저작권 푸터 (#033~#037)
- [x] 반응형 WindowSizeClass·가로·폴더블 (#038~#040, QA 템플릿 #041)
- [x] Firestore 보안 규칙·통합테스트 템플릿·규칙 연동 버그수정 (#042~#044)

## 빌드

```bash
./gradlew :app:assembleDebug
```

최소 SDK 26 / 타겟 SDK 36 / Jetpack Compose · Kotlin 2.3.0
