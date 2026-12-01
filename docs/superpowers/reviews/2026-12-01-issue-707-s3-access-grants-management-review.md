# #707 S3 Access Grants 관리 API 최종 7-Tier 리뷰

**리뷰 일자**: 2026-12-01
**검토 기준**: `feat/issue-707-access-grants-management-api`의 `develop` 기준 diff
**기준 merge base**: `07482e103545f4dbaf33afe2113808cf22943ad4`
**범위**: Spring Boot 4와 Ktor 3의 S3 Access Grants 관리 facade 10개, JVM default 호환성, 테스트·정적 검사·문서
**판정**: 구현 로컬 gate PASS — P0=0, P1=0, P2=0. PR/hosted CI/merge는 별도 gate다.

## SPW-01 — 계약과 변경 경계

- 기존 `getDataAccess`, `listCallerAccessGrants`, `listAccessGrants`,
  `listAccessGrantsInstances`, `listAccessGrantsLocations` 5개는 그대로 유지했다.
- `create/get/deleteAccessGrant`, `create/get/deleteAccessGrantsInstance`,
  `create/get/update/deleteAccessGrantsLocation` 10개를 native AWS Java/Kotlin
  request/response 타입으로 추가했다.
- 두 public interface의 새 메서드는 `-jvm-default=enable`을 이용한 default method다.
  기존 caller-owned 구현체는 새 메서드를 구현하지 않아도 되며, default는 SDK를 호출하지 않고
  payload 없는 정확한 `UnsupportedOperationException`을 던진다.
- Spring은 `S3ControlAsyncClient`와 `await()`를 한 번 호출하고, Ktor는
  `S3ControlClient` native suspend 메서드를 한 번 호출한다. request/response 변환,
  retry/backoff/timeout, 예외 wrapping, client close를 추가하지 않았다.

## SPW-02 — 7-Tier 결과

| Tier | 검토 내용 | 결과 | 근거 |
|---|---|---:|---|
| 1. 소스/API | 두 interface와 두 template의 15개 facade 메서드, native 타입, fallback 메시지, Detekt suppress 범위 | PASS | 구현 diff와 `javap -public` |
| 2. 실패/재시도/테스트 | delegation, nullable/unknown enum, `AccessDenied`, cancellation, 정확히 1회 호출, close 비개입 | PASS | Access Grants 58 tests: Spring 27, Ktor 31; failure/error/skipped 0 |
| 3. CI/도구체인 | Gradle configuration cache, module test, Detekt, compatibility aggregate, JAR 산출 | PASS | 모든 명령 `BUILD SUCCESSFUL`; Spring compatibilityTest 64 passing |
| 4. API/ABI | 기존 5개 JVM descriptor 보존, 신규 10개 additive default, legacy source/bytecode 실행 | PASS | pre-change JAR guard, `verifyIssue707AccessGrantsLegacyBytecode`, `javap -public -s` |
| 5. lifecycle/보안 | caller-owned Ktor client는 실패·취소에서 close 0회, plugin-owned lifecycle은 기존 stop 경로 유지; fallback에 request payload 없음 | PASS | Ktor plugin test, compatibility fixture, 예외 메시지 assertion |
| 6. 문서/사용자 계약 | root/Ktor English·Korean README와 두 KDoc의 지원 15개·deferred native-only 범위 parity | PASS | source-name audit 통과, README/KDoc matrix 확인 |
| 7. 운영/역사/릴리스 | dependency scope, real AWS/emulator, release, observability, rollback 경계와 잔여 위험 | PASS with N/A | 새 dependency·운영 호출·release 변경 없음; PR/hosted CI는 후속 gate |

## SPW-03 — 테스트와 실패한 시도

- Spring Access Grants package XML: `9 + 17 + 1 = 27` tests, failures/errors/skipped 모두 0.
- Ktor Access Grants package XML: `1 + 20 + 10 = 31` tests, failures/errors/skipped 모두 0.
- 두 모듈 전체 테스트: `1,514 passing`, `3 pending`, failure/error 0. pending은 기존 모듈 테스트의
  명시적 pending이며 #707 테스트 실패로 분류하지 않았다.
- 구현 중 Ktor template 테스트에서 공유 MockK 호출 이력이 누적되어 기존 `exactly = 1` 검증이
  실패했다. 테스트 시작 시 `clearMocks`를 적용해 격리를 고정했고, 이후 재실행은 통과했다.
- 초기 fixture compile task의 `doFirst` closure가 configuration cache에서 receiver를 잃는 문제가
  발생했다. 이를 제거하고 입력 JAR 검증을 `VerifyIssue707AccessGrantsPreChangeJarsTask`로
  승격해 configuration-cache-safe한 검증 task로 고정했다.

## SPW-04 — 공개 변경 위험과 처분

| 등급 | 건수 | 처분 |
|---|---:|---|
| P0 | 0 | 차단 이슈 없음 |
| P1 | 0 | 호환성·lifecycle·예외 전파 위험 없음 |
| P2 | 0 | 공개 API 범위와 문서가 계획과 일치 |
| P3 | 1 관찰 | terminology audit의 기존 root `README.md` `snapshot` loanword 5건(라인 72, 409, 585, 587); #707 diff에서 새로 만들지 않았으므로 별도 문서 정리 범위로 이월 |

P3 관찰은 구현 차단 사유가 아니며, 이번 변경의 README/KDoc source-name parity는 통과했다.
별도 독립 reviewer attestation은 확보하지 않았으므로 이 문서는 leader-owned 최종 검토로 한정한다.

## SPW-05 — 잔여 위험과 delivery gate

- 실제 AWS 계정, IAM 권한, quota, emulator capability는 사용하지 않았다. native request/response
  위임과 fake/mock 계약까지만 검증했다.
- Identity Center associate/dissociate, instance prefix, instance resource policy, paginator/Flow
  facade는 의도적으로 추가하지 않았고 native SDK client 범위로 남겼다.
- pre-change API는 승인된 `develop` merge base의 5개 JVM 메서드를 고정한 committed stub source에서
  매번 격리 JAR로 생성하며, fixture가 post-change JAR에서 실행되고 fallback 메시지와 direct
  new-symbol 부재를 확인한다. 이는 hosted consumer matrix의 대체가 아니다.
- PR #708의 첫 hosted run은 clean runner에 수동 pre-change JAR이 없어서 fixture compile이 실패했다.
  `src/abi-fixtures/issue-707-s3-access-grants-pre-change`의 Spring/Ktor stub을 Gradle task graph에
  연결해 clean checkout에서도 동일한 ABI 입력을 재현하도록 수정했다. 수정 후 hosted exact-head
  CI 재검증은 별도 delivery gate로 남긴다.
- PR 생성 후에는 같은 exact head의 hosted required checks, review/thread read-back, mergeability를
  새로 확인해야 한다. 이 로컬 gate에서는 PR/merge/push를 수행하지 않는다.

**최종 상태**: 로컬 구현·검증 `DONE`; PR/hosted CI/merge `PENDING (별도 승인 필요)`.
