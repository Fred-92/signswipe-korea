# 비공개 테스트 출시 체크리스트

## 자동 게이트

- [ ] `verifyArchitecture`, `validateContent`, 모든 단위 테스트 통과
- [ ] lint·detekt·debug/release assemble 통과
- [ ] API 35 에뮬레이터 계측 테스트 통과
- [ ] 영어·일본어 문자열과 접근성 라벨 검사 통과
- [ ] 콘텐츠 승인·권리 만료·에셋 checksum 검사 통과

## 수동 게이트

- [ ] 실제 저사양 Android 기기에서 시작·스와이프·음성·카메라 확인
- [ ] TalkBack, 큰 글꼴, 동작 줄이기 확인
- [ ] 오프라인 첫 실행과 앱 재시작 복원 확인
- [ ] Firebase 프로젝트, 익명 인증, 보안 규칙, 삭제 Cloud Function 연결 확인
- [ ] 원격 콘텐츠 공개 키와 플래그 환경값 주입 확인
- [ ] Play Console Data safety, 개인정보 처리방침 URL, 스토어 이미지 입력
- [ ] 내부 QA 승인 후 비공개 트랙에 AAB 업로드

실제 Play Console 게시와 Firebase 운영 연결은 계정 권한 및 운영 비밀값이 있는 릴리스 담당자가 수행한다.
