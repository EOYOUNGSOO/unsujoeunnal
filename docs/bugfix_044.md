# 버그 수정 기록 (#044)

#043에서 발견될 수 있는 **보안 규칙 연동 치명 이슈**를 배포 전에 선제 수정했습니다.

## 수정 목록

| 우선순위 | 이슈 | 조치 | 상태 |
|---|---|---|---|
| 치명 | 그룹 생성 경로에서 익명 인증 없이 Firestore create → 규칙 배포 후 PERMISSION_DENIED | `GroupRepository.createGroup` 시작 시 `ensureAnonymousSignIn()` | 수정 완료 |
| 치명 | gameSessions `createdByUid == auth.uid` — uid 공란 업로드 실패 | `GameSessionRepository.uploadGameSession`에서 익명 인증 보장 후 uid 강제 | 수정 완료 |
| 치명 | 이관 발급/승계·옵트인 업데이트 시 미인증 레이스 | `issueTransferCode` / `claimAdmin` / `setNationalRankingOptIn`에 인증 보장 | 수정 완료 |
| 일반 | 부서원 쓰기 시 인증 레이스 | `MemberRepository` add/rename/delete에 `ensureAuth()` | 수정 완료 |

## 회귀 확인 (개발 자체)
- [x] `assembleDebug` 성공
- [ ] 규칙 콘솔/CLI 배포 후 스모크(그룹 생성·게임·댓글) — 운영/QA 환경에서 수행

## 이월(사소)
- 실기기 QA(#041/#043)에서 새로 잡히는 문구·여백 이슈는 배포 후 백로그로 이관 가능
