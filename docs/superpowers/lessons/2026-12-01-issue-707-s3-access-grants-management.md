# #707 S3 Access Grants 관리 API 구현 lesson

## 결정

- AWS SDK 모델을 새 domain DTO로 감싸지 않고 Java SDK v2와 AWS SDK for Kotlin의
  request/response 타입을 그대로 노출했다. 이 선택으로 nullable 필드, unknown enum,
  SDK 예외와 cancellation identity를 호출자에게 보존한다.
- public operations interface에는 JVM default fallback을 두고, 실제 template만 native client를
  한 번 호출한다. 기존 5개 메서드만 구현한 caller-owned 구현체의 source/binary compatibility를
  유지하면서 관리 API를 확장할 수 있었다.
- Spring `s3control`의 기존 `compileOnly`와 Ktor `api` 경계를 유지했다. 새 dependency,
  retry/backoff/timeout, logging, client lifecycle abstraction은 추가하지 않았다.

## 검증에서 얻은 교훈

1. Kotlin suspend interface의 호환성은 source compile만으로 충분하지 않다. `-jvm-default=enable`,
   pre-change JAR, `Continuation` descriptor, post-change legacy bytecode 실행을 하나의 Gradle
   gate로 묶어야 default fallback과 기존 method descriptor를 함께 증명할 수 있다.
2. configuration-cache를 사용하는 Gradle custom task에서는 project receiver를 캡처한 `doFirst`
   closure가 재생성 시 깨질 수 있다. 입력은 `@InputDirectory`/전용 task action으로 이동하고,
   task graph가 pre-change JAR 존재와 public signature를 먼저 검증하도록 해야 한다.
3. 공유 MockK client를 사용하는 delegation 테스트는 호출 이력을 테스트별로 초기화해야 한다.
   그렇지 않으면 구현이 올바른데도 `exactly = 1`이 이전 테스트의 호출 때문에 실패한다.
4. native SDK response contract는 대표 nullable/unknown enum을 실제 모델로 검증하되, 모델에 해당
   필드가 없는 delete response에는 억지 assertion을 추가하지 않는 것이 정확하다.
5. hosted clean runner에서는 로컬에서 수동으로 복사한 pre-change JAR을 재현할 수 없다. ABI
   fixture는 `src/abi-fixtures/issue-707-s3-access-grants-pre-change`의 committed stub source에서
   매번 격리 JAR을 만들도록 연결해야 `build`와 compatibility gate가 동일한 입력을 사용한다.

## 검증 증적

- Access Grants package tests: Spring 27, Ktor 31, 합계 58; failure/error/skipped 0.
- 두 모듈 전체 테스트: 1,514 passing, 3 pending, failure/error 0.
- `:bluetape4k-aws-spring-boot:detekt`와 `:bluetape4k-aws-ktor:detekt`: 통과.
- `verifyIssue707AccessGrantsPreChangeJars`, `verifyIssue707AccessGrantsLegacyBytecode`,
  `compatibilityCheck`, 두 module `jar`: 통과.
- `javap -public -s`: 기존 5개 descriptor 보존 및 신규 10개 additive default 확인.
- README/KDoc source-name audit와 `git diff --check`: 통과.

## N/A와 후속 범위

- real AWS/IAM, emulator capability, benchmark, release/publish, observability, dependency catalog
  변경은 이번 이슈 범위가 아니며 실행하지 않았다.
- Identity Center, prefix, resource policy, paginator/Flow는 native SDK 사용 경계로 문서화했다.
- terminology audit의 root `README.md` 기존 `snapshot` loanword 5건은 이번 diff와 무관한 별도 유지보수
  항목으로 남겼다.
- PR 생성·hosted CI·merge는 새 exact-head 검증과 fresh approval 후에만 진행한다.
