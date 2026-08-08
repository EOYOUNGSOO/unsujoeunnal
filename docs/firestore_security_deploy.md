# Firestore 보안 규칙 배포 안내 (#042)

## 파일
- `firestore.rules` — 정식 보안 규칙
- `firestore.indexes.json` — 색인 (collection group 등)
- `firebase.json` — CLI 배포 설정

## 배포 방법

### A. Firebase 콘솔
1. Firebase Console → Firestore → 규칙
2. `firestore.rules` 내용 붙여넣기 → 게시
3. 색인은 Firestore → 색인에서 `firestore.indexes.json` 반영 또는 앱 실행 시 콘솔 링크 생성

### B. Firebase CLI
```bash
firebase use <project-id>
firebase deploy --only firestore:rules,firestore:indexes
```

## 설계 한계 (사업계획서 6장)
- `adminToken`은 그룹 문서 읽기 시 함께 노출될 수 있어 “비밀값”이 아님
- 관리자 메뉴 실질 제어는 앱 UI의 AdminGuard(#011)
- 본 규칙은 위생 수준(스키마·본인 댓글·세션 불변·존재하지 않는 그룹 쓰기 방지)

## 배포 후 필수 스모크
- [ ] 그룹 생성 / 참여
- [ ] 부서원 등록
- [ ] 게임 완료 → gameSessions 업로드
- [ ] 댓글 작성·본인 삭제
- [ ] 관리자 이관 코드 발급·승계
- [ ] 전국 랭킹 옵트인 토글
