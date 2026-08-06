# 운수좋은날 (Unsujoeunnal)

부서 단위 사다리게임·당첨 기록·랭킹을 제공하는 Android 앱입니다.

## 진행 상태 (2026-08-06)

- [x] Android Studio / Compose 프로젝트 초기 생성 (`com.dept.unsujoeunnal`)
- [x] 패키지 구조·테마·Navigation 스켈레톤·스텁 화면 세팅
- [x] Firebase 제외 Gradle 의존성 반영 (DataStore, ZXing, Glance 등)
- [ ] Firebase 연동 (#002 예정)

## 빌드

```bash
./gradlew :app:assembleDebug
```

최소 SDK 26 / 타겟 SDK 36 / Jetpack Compose
