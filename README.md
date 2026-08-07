# 운수좋은날 (Unsujoeunnal)

부서 단위 사다리게임·당첨 기록·랭킹을 제공하는 Android 앱입니다.

## 진행 상태 (2026-08-07)

- [x] Android Studio / Compose 프로젝트 초기 생성 (`com.dept.unsujoeunnal`)
- [x] 패키지 구조·테마·Navigation 스켈레톤·스텁 화면 세팅
- [x] Gradle 의존성 (Compose / DataStore / ZXing / Glance / WindowSizeClass)
- [x] Firebase 연동 (BOM / Auth / Firestore, `google-services` 플러그인)
- [x] WBS 3 Gradle 의존성 점검 완료 (#003)
- [x] OnboardingScreen UI (3분기 선택/생성/참여) (#004)
- [ ] 그룹 생성·참여·QR 실제 로직 (#005~#007 예정)

## 빌드

```bash
./gradlew :app:assembleDebug
```

최소 SDK 26 / 타겟 SDK 36 / Jetpack Compose · Kotlin 2.3.0
