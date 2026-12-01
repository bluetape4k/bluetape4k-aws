# S3 Access Grants 관리 API parity Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `aws-spring-boot`과 `aws-ktor`의 S3 Access Grants facade에 공통 관리 작업 10개를 native AWS SDK request/response 타입으로 추가하고, 기존 caller-owned 구현체와 client lifecycle 호환성을 보존한다.

**Architecture:** 기존 두 public operations interface에 JVM default unsupported 메서드를 additive하게 추가한다. Spring template은 `S3ControlAsyncClient`와 `await()`로, Ktor template은 `S3ControlClient` suspend API로 한 번씩 위임하며, auto-configuration/plugin/client 소유권은 변경하지 않는다. 테스트는 fake client delegation, legacy implementation source/binary compatibility, nullable/unknown enum, retry·cancellation·close 계약을 분리해 검증한다.

**Tech Stack:** Kotlin/JVM, Kotlin coroutines, AWS Java SDK v2 S3 Control `2.57.7`, AWS SDK for Kotlin S3 Control `1.9.38`, Spring Boot 4 auto-configuration, Ktor 3 plugin, JUnit 5, MockK, Kluent/bluetape assertions, Gradle, `javap`, Detekt. 새 dependency와 real AWS/emulator 호출은 추가하지 않는다.

---

## 계획 전제와 변경 경계

- 승인 spec: [`2026-12-01-issue-707-s3-access-grants-management-design.md`](../specs/2026-12-01-issue-707-s3-access-grants-management-design.md)
- 작업 브랜치: `feat/issue-707-access-grants-management-api`
- 기준: `develop` at `07482e103545f4dbaf33afe2113808cf22943ad4`
- 지원 작업: `create/get/deleteAccessGrant`, `create/get/deleteAccessGrantsInstance`, `create/get/update/deleteAccessGrantsLocation`
- 보류 작업: Identity Center associate/dissociate, instance prefix, instance resource policy, paginator/Flow facade
- Spring dependency 경계: `software.amazon.awssdk:s3control`은 기존 `compileOnly`
- Ktor dependency 경계: `aws.sdk.kotlin:s3control`은 기존 public model 노출을 위한 `api`
- `S3AccessGrantsOperations`와 `S3AccessGrantsKtorOperations`의 기존 5개 메서드 시그니처와 동작은 변경하지 않는다.
- 새 default fallback은 SDK client를 호출하지 않고 payload 없는 `UnsupportedOperationException`만 던진다.
- PR 생성·병합, release, IAM provisioning, dependency/catalog 변경은 이 계획의 범위 밖이다.

## 파일 지도

### 공개 API와 구현

- Modify: `aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsOperations.kt`
- Modify: `aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsCoroutinesTemplate.kt`
- Modify: `aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorOperations.kt`
- Modify: `aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorTemplate.kt`

### 테스트와 호환성 fixture

- Modify: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsCoroutinesTemplateTest.kt`
- Modify: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsAutoConfigurationTest.kt`
- Modify: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/NoopS3AccessGrantsOperations.kt`
- Create: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsOperationsCompatibilityTest.kt`
- Modify: `aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorTemplateTest.kt`
- Modify: `aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorPluginTest.kt`
- Create: `aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorOperationsCompatibilityTest.kt`
- Modify: root `build.gradle.kts` to register the exact `verifyIssue707AccessGrantsLegacyBytecode` compatibility task
- Create: `docs/superpowers/fixtures/issue-707/spring/LegacyS3AccessGrantsOperations.kt`
- Create: `docs/superpowers/fixtures/issue-707/ktor/LegacyS3AccessGrantsKtorOperations.kt`
- Create: `docs/superpowers/fixtures/issue-707/spring/LegacyS3AccessGrantsConsumer.kt`
- Create: `docs/superpowers/fixtures/issue-707/ktor/LegacyS3AccessGrantsKtorConsumer.kt`

### 공개 문서와 검토 산출물

- Modify: `README.md`, `README.ko.md`
- Modify: `aws-ktor/README.md`, `aws-ktor/README.ko.md`
- Create: `docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-plan-review.md`
- Create: `docs/superpowers/lessons/2026-12-01-issue-707-s3-access-grants-management.md`

---

## Task 0: 구현 전 기준선과 계획 검토 게이트

**Files:**

- Read: 승인 spec, 위 파일 지도, 현재 `develop` 기준 commit
- Create: `docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-plan-review.md`

- [x] **Step 1: clean worktree와 기준 head를 확인한다.**

  ```bash
  test "$(git branch --show-current)" = "feat/issue-707-access-grants-management-api"
  test "$(git merge-base HEAD origin/develop)" = "07482e103545f4dbaf33afe2113808cf22943ad4"
  test -z "$(git status --porcelain=v1)"
  git diff --check
  ```

  Expected: feature branch의 merge base가 승인된 `develop` commit이고 working tree가 clean이다. plan checkpoint commit을 포함한 이후 HEAD를 특정 hash로 고정하지 않는다. 다른 변경이 보이면 해당 변경을 버리지 말고 계획 실행을 중단한다.

- [x] **Step 2: baseline Access Grants 테스트를 fresh 실행한다.**

  ```bash
  ./gradlew :bluetape4k-aws-spring-boot:cleanTest \
    :bluetape4k-aws-spring-boot:test \
    --tests 'io.bluetape4k.aws.spring.s3.accessgrants.*' \
    --no-build-cache --no-daemon
  ./gradlew :bluetape4k-aws-ktor:cleanTest \
    :bluetape4k-aws-ktor:test \
    --tests 'io.bluetape4k.aws.ktor.s3.accessgrants.*' \
    --no-build-cache --no-daemon
  ```

  Expected: 각 모듈 `BUILD SUCCESSFUL`; Spring 14개와 Ktor 14개, failure/error/skipped 0을 XML과 Gradle 출력으로 기록한다.

- [x] **Step 3: 승인된 spec과 이 계획의 traceability를 표로 확인한다.**

  계획 review artifact에 다음을 기록한다: six-lens 독립 검토, spec의 10개 작업과 파일/테스트 매핑, default fallback source/binary 계약, README/KDoc 네 경로, rollback/N/A, P0/P1/P2/P3 결과. 구현 전 계획 승인 전에는 RED 또는 production code를 변경하지 않는다.

## Task 1: legacy compatibility와 public API RED 고정

**Files:**

- Create: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsOperationsCompatibilityTest.kt`
- Create: `aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorOperationsCompatibilityTest.kt`
- Modify: 두 기존 template test 파일에 10개 delegation 테스트의 RED를 추가

- [x] **Step 1: 기존 5개만 구현한 caller-owned fixture를 작성한다.**

  각 fixture는 현재 interface의 `getDataAccess`, `listCallerAccessGrants`, `listAccessGrants`, `listAccessGrantsInstances`, `listAccessGrantsLocations`만 override한다. 새 메서드는 fixture 소스에 작성하지 않는다. 아래 호출 계약을 테스트에 고정한다.

  ```kotlin
  val request = CreateAccessGrantRequest.builder().build()
  val error = assertFailsWith<UnsupportedOperationException> {
      runTest { legacy.createAccessGrant(request) }
  }
  error.message shouldNotContain request.toString()
  error.message shouldContain "createAccessGrant"
  ```

  Ktor fixture는 `CreateAccessGrantRequest { }` Kotlin builder로 같은 검증을 수행한다. 이 단계의 expected RED는 새 interface 메서드가 아직 없거나, default fallback이 아직 없어서 fixture 호출이 컴파일되지 않는 것이다.

- [x] **Step 2: Spring template의 10개 delegation RED를 작성한다.**

  `S3AccessGrantsCoroutinesTemplateTest`에 아래 10개 테스트 이름과 타입쌍을 추가하고, 각 fake future의 응답 identity와 `verify(exactly = 1)`를 요구한다.

  | 테스트 이름 | request/response | client 호출 |
  | --- | --- | --- |
  | `createAccessGrant delegates to S3 Control async client` | `CreateAccessGrantRequest`/`CreateAccessGrantResponse` | `client.createAccessGrant(request)` |
  | `getAccessGrant delegates to S3 Control async client` | `GetAccessGrantRequest`/`GetAccessGrantResponse` | `client.getAccessGrant(request)` |
  | `deleteAccessGrant delegates to S3 Control async client` | `DeleteAccessGrantRequest`/`DeleteAccessGrantResponse` | `client.deleteAccessGrant(request)` |
  | `createAccessGrantsInstance delegates to S3 Control async client` | `CreateAccessGrantsInstanceRequest`/`CreateAccessGrantsInstanceResponse` | `client.createAccessGrantsInstance(request)` |
  | `getAccessGrantsInstance delegates to S3 Control async client` | `GetAccessGrantsInstanceRequest`/`GetAccessGrantsInstanceResponse` | `client.getAccessGrantsInstance(request)` |
  | `deleteAccessGrantsInstance delegates to S3 Control async client` | `DeleteAccessGrantsInstanceRequest`/`DeleteAccessGrantsInstanceResponse` | `client.deleteAccessGrantsInstance(request)` |
  | `createAccessGrantsLocation delegates to S3 Control async client` | `CreateAccessGrantsLocationRequest`/`CreateAccessGrantsLocationResponse` | `client.createAccessGrantsLocation(request)` |
  | `getAccessGrantsLocation delegates to S3 Control async client` | `GetAccessGrantsLocationRequest`/`GetAccessGrantsLocationResponse` | `client.getAccessGrantsLocation(request)` |
  | `updateAccessGrantsLocation delegates to S3 Control async client` | `UpdateAccessGrantsLocationRequest`/`UpdateAccessGrantsLocationResponse` | `client.updateAccessGrantsLocation(request)` |
  | `deleteAccessGrantsLocation delegates to S3 Control async client` | `DeleteAccessGrantsLocationRequest`/`DeleteAccessGrantsLocationResponse` | `client.deleteAccessGrantsLocation(request)` |

- [x] **Step 3: Ktor template의 10개 delegation RED를 작성한다.**

  `S3AccessGrantsKtorTemplateTest`에 동일한 10개 테스트를 `runSuspendIO`, `coEvery`, `coVerify(exactly = 1)`로 작성한다. 각 결과는 `shouldBeSameInstanceAs response`로 native response identity를 증명하고, MockK `slot`/`capture`와 `shouldBeSameInstanceAs request`로 각 request instance가 그대로 전달되는지 검증한다.

- [x] **Step 4: RED만 실행하고 실패 원인을 기록한다.**

  ```bash
  ./gradlew :bluetape4k-aws-spring-boot:test \
    --tests 'io.bluetape4k.aws.spring.s3.accessgrants.S3AccessGrantsCoroutinesTemplateTest' \
    --tests 'io.bluetape4k.aws.spring.s3.accessgrants.S3AccessGrantsOperationsCompatibilityTest' \
    --no-daemon
  ./gradlew :bluetape4k-aws-ktor:test \
    --tests 'io.bluetape4k.aws.ktor.s3.accessgrants.S3AccessGrantsKtorTemplateTest' \
    --tests 'io.bluetape4k.aws.ktor.s3.accessgrants.S3AccessGrantsKtorOperationsCompatibilityTest' \
    --no-daemon
  ```

  Expected: 새 메서드가 없다는 compile failure 또는 default fallback 부재로 인한 assertion failure가 관찰된다. RED를 통과로 기록하지 않는다.

## Task 2: 두 operations interface의 additive default API

**Files:**

- Modify: `aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsOperations.kt`
- Modify: `aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorOperations.kt`
- Modify: 두 compatibility test와 `NoopS3AccessGrantsOperations.kt`

- [x] **Step 1: native imports와 Korean KDoc를 추가한다.**

  각 interface에 다음 request/response import와 per-method Korean KDoc를 추가한다: `CreateAccessGrant`, `GetAccessGrant`, `DeleteAccessGrant`, `CreateAccessGrantsInstance`, `GetAccessGrantsInstance`, `DeleteAccessGrantsInstance`, `CreateAccessGrantsLocation`, `GetAccessGrantsLocation`, `UpdateAccessGrantsLocation`, `DeleteAccessGrantsLocation`의 Request/Response 쌍.

- [x] **Step 2: payload 없는 default fallback을 구현한다.**

  각 interface에 아래와 같은 private helper와 10개 `suspend` default method를 추가한다. 메서드 이름과 반환 타입은 작업 매트릭스와 정확히 일치시킨다.

  ```kotlin
  private fun unsupportedManagementOperation(operation: String): Nothing =
      throw UnsupportedOperationException(
          "S3 Access Grants operation '$operation' is not supported by this implementation."
      )

  suspend fun createAccessGrant(request: CreateAccessGrantRequest): CreateAccessGrantResponse =
      unsupportedManagementOperation("createAccessGrant")
  ```

  위 패턴을 나머지 9개에 동일하게 적용하되 request/response 타입과 operation 문자열만 각각 `getAccessGrant`, `deleteAccessGrant`, `createAccessGrantsInstance`, `getAccessGrantsInstance`, `deleteAccessGrantsInstance`, `createAccessGrantsLocation`, `getAccessGrantsLocation`, `updateAccessGrantsLocation`, `deleteAccessGrantsLocation`으로 바꾼다. request 값은 예외에 포함하지 않는다. Kotlin/JVM default 설정(`-jvm-default=enable`)을 확인하고 private helper가 public API에 노출되지 않는지 `javap`로 확인한다.

- [x] **Step 3: 기존 custom implementation과 Noop fixture를 검증한다.**

  `NoopS3AccessGrantsOperations`는 기존 5개만 유지한다. compatibility test는 새 메서드를 override하지 않은 구현체의 source compile, default unsupported message, SDK client 미호출을 검증한다.

- [x] **Step 4: interface RED를 GREEN으로 전환한다.**

  ```bash
  ./gradlew :bluetape4k-aws-spring-boot:test \
    --tests '*S3AccessGrantsOperationsCompatibilityTest' \
    --tests '*S3AccessGrantsAutoConfigurationTest' --no-daemon
  ./gradlew :bluetape4k-aws-ktor:test \
    --tests '*S3AccessGrantsKtorOperationsCompatibilityTest' \
    --tests '*S3AccessGrantsKtorPluginTest' --no-daemon
  ```

  Expected: legacy fixture가 compile되고 새 메서드 호출은 payload 없는 `UnsupportedOperationException`으로 실패하며, Spring custom bean/Ktor injected operations가 계속 자동 구성/template에서 back off한다.

## Task 3: Spring async template native delegation

**Files:**

- Modify: `aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsCoroutinesTemplate.kt`
- Modify: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsCoroutinesTemplateTest.kt`

- [x] **Step 1: 10개 native delegation을 구현한다.**

  각 override는 다음 형태를 유지한다.

  ```kotlin
  override suspend fun createAccessGrant(
      request: CreateAccessGrantRequest,
  ): CreateAccessGrantResponse =
      s3ControlAsyncClient.createAccessGrant(request).await()
  ```

  나머지 9개도 같은 단일-expression 형태로 구현한다. `withContext`, retry, sleep, timeout, request copy/default, exception wrapping을 추가하지 않는다. `await()` cancellation과 native SDK exception identity를 보존한다.

- [x] **Step 2: request/response와 error contract 테스트를 GREEN으로 만든다.**

  10개 테스트는 fake future가 반환한 response와 결과가 같은 instance인지, client operation이 정확히 한 번 호출되는지 확인한다. 각 Java response에 SDK가 선언한 nullable 필드가 있으면 null과 설정값을 교차 검증하고, enum 필드가 있으면 `UNKNOWN_TO_SDK_VERSION` 값을 그대로 반환하는지 대표 response fixture로 검증한다. 하나의 테스트는 `CompletableFuture`를 exceptionally complete해 SDK exception이 그대로 전파되는지, 하나는 cancelled future로 coroutine cancellation이 감싸지지 않는지 확인한다.

- [x] **Step 3: Spring guard/lifecycle 회귀를 실행한다.**

  ```bash
  ./gradlew :bluetape4k-aws-spring-boot:test \
    --tests 'io.bluetape4k.aws.spring.s3.accessgrants.*' --no-daemon
  ```

  Expected: 기존 classpath/property guard, custom client/operations backoff, close method, customizer order 테스트와 새 delegation/compatibility 테스트가 모두 통과한다.

## Task 4: Ktor suspend template native delegation

**Files:**

- Modify: `aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorTemplate.kt`
- Modify: `aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorTemplateTest.kt`

- [x] **Step 1: 10개 native suspend delegation을 구현한다.**

  ```kotlin
  override suspend fun createAccessGrant(
      request: CreateAccessGrantRequest,
  ): CreateAccessGrantResponse =
      s3ControlClient.createAccessGrant(request)
  ```

  나머지 9개도 같은 단일 호출로 구현한다. Kotlin SDK response와 nullable 값을 변환하지 않고 그대로 반환한다. retry/backoff/timeout/dispatcher/client close를 template에 넣지 않는다.

- [x] **Step 2: nullable/unknown enum/native response contract를 추가한다.**

  아래 response matrix의 두 SDK 타입을 각각 fixture로 만들고, 선언된 nullable 필드는 null과 설정값을 모두 검증한다. `Delete*Response`는 SDK 모델에 nullable/enum 필드가 없음을 확인하는 행으로 남긴다.

  | 의미 | Java response nullable/enum contract | Kotlin response nullable/enum contract |
  | --- | --- | --- |
  | grant 생성 | `CreateAccessGrantResponse`: `createdAt`, `accessGrantId`, `accessGrantArn`, `grantee`, `accessGrantsLocationId`, `accessGrantsLocationConfiguration`, `permission`, `applicationArn`, `grantScope`; `permission=UNKNOWN_TO_SDK_VERSION` | `CreateAccessGrantResponse`: `createdAt`, `accessGrantId`, `accessGrantArn`, `grantee`, `accessGrantsLocationId`, `accessGrantsLocationConfiguration`, `permission`, `applicationArn`, `grantScope`; `permission=Permission.SdkUnknown("ADMIN")` |
  | grant 조회 | `GetAccessGrantResponse`: `createdAt`, `accessGrantId`, `accessGrantArn`, `grantee`, `permission`, `accessGrantsLocationId`, `accessGrantsLocationConfiguration`, `grantScope`, `applicationArn`; `permission=UNKNOWN_TO_SDK_VERSION` | `GetAccessGrantResponse`: `createdAt`, `accessGrantId`, `accessGrantArn`, `grantee`, `permission`, `accessGrantsLocationId`, `accessGrantsLocationConfiguration`, `grantScope`, `applicationArn`; `permission=Permission.SdkUnknown("ADMIN")` |
  | grant 삭제 | `DeleteAccessGrantResponse`: nullable/enum 필드 없음 확인 | `DeleteAccessGrantResponse`: nullable/enum 필드 없음 확인 |
  | instance 생성 | `CreateAccessGrantsInstanceResponse`: `createdAt`, `accessGrantsInstanceId`, `accessGrantsInstanceArn`, `identityCenterArn`, `identityCenterInstanceArn`, `identityCenterApplicationArn`; enum 없음 | `CreateAccessGrantsInstanceResponse`: `createdAt`, `accessGrantsInstanceId`, `accessGrantsInstanceArn`, `identityCenterArn`, `identityCenterInstanceArn`, `identityCenterApplicationArn`; enum 없음 |
  | instance 조회 | `GetAccessGrantsInstanceResponse`: `accessGrantsInstanceArn`, `accessGrantsInstanceId`, `identityCenterArn`, `identityCenterInstanceArn`, `identityCenterApplicationArn`, `createdAt`; enum 없음 | `GetAccessGrantsInstanceResponse`: `accessGrantsInstanceArn`, `accessGrantsInstanceId`, `identityCenterArn`, `identityCenterInstanceArn`, `identityCenterApplicationArn`, `createdAt`; enum 없음 |
  | instance 삭제 | `DeleteAccessGrantsInstanceResponse`: nullable/enum 필드 없음 확인 | `DeleteAccessGrantsInstanceResponse`: nullable/enum 필드 없음 확인 |
  | location 생성 | `CreateAccessGrantsLocationResponse`: `createdAt`, `accessGrantsLocationId`, `accessGrantsLocationArn`, `locationScope`, `iamRoleArn`; enum 없음 | `CreateAccessGrantsLocationResponse`: `createdAt`, `accessGrantsLocationId`, `accessGrantsLocationArn`, `locationScope`, `iamRoleArn`; enum 없음 |
  | location 조회 | `GetAccessGrantsLocationResponse`: `createdAt`, `accessGrantsLocationId`, `accessGrantsLocationArn`, `locationScope`, `iamRoleArn`; enum 없음 | `GetAccessGrantsLocationResponse`: `createdAt`, `accessGrantsLocationId`, `accessGrantsLocationArn`, `locationScope`, `iamRoleArn`; enum 없음 |
  | location 갱신 | `UpdateAccessGrantsLocationResponse`: `createdAt`, `accessGrantsLocationId`, `accessGrantsLocationArn`, `locationScope`, `iamRoleArn`; enum 없음 | `UpdateAccessGrantsLocationResponse`: `createdAt`, `accessGrantsLocationId`, `accessGrantsLocationArn`, `locationScope`, `iamRoleArn`; enum 없음 |
  | location 삭제 | `DeleteAccessGrantsLocationResponse`: nullable/enum 필드 없음 확인 | `DeleteAccessGrantsLocationResponse`: nullable/enum 필드 없음 확인 |

  Java enum은 `UNKNOWN_TO_SDK_VERSION`, Kotlin enum은 `Permission.SdkUnknown("ADMIN")`를 사용한다. 실제 SDK source/javap 선언과 위 matrix가 다르면 구현 전에 matrix를 수정하고, enum이 없는 행은 생략 근거를 테스트 표에 남긴다.

- [x] **Step 3: Ktor plugin lifecycle/ownership 회귀를 실행한다.**

  ```bash
  ./gradlew :bluetape4k-aws-ktor:test \
    --tests 'io.bluetape4k.aws.ktor.s3.accessgrants.*' --no-daemon
  ```

  Expected: injected operations/client는 close되지 않고, plugin-created client는 기존 registry/shutdown 경로에서 한 번만 close되며, 새 관리 호출은 runtime lifecycle을 변경하지 않는다.

## Task 5: 실패·권한·retry·lifecycle 계약 보강

**Files:**

- Modify: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsAutoConfigurationTest.kt`
- Modify: `aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorPluginTest.kt`
- Modify: 두 template test와 compatibility test

- [x] **Step 1: `AccessDenied`와 validation exception 투명성을 검증한다.**

  fake client가 원래 SDK exception을 던지도록 하고 결과 exception instance/type/message가 변형되지 않는지 확인한다. `request.toString()`, credential, policy, ARN/prefix 값이 새 예외나 로그에 삽입되지 않는 assertion을 둔다.

- [x] **Step 2: facade 자체 retry/backoff/timeout 부재를 검증한다.**

  mutating operation fake client가 한 번의 호출에서 실패하도록 구성하고 invocation count가 1인지 확인한다. 테스트에는 `delay`, `sleep`, retry helper를 사용하지 않는다. caller/SDK client 설정이 유일한 retry/deadline 주체라는 KDoc와 함께 검증한다.

- [x] **Step 3: 예외/cancellation 시 client 소유권을 검증한다.**

  Ktor injected client는 template 호출이 실패하거나 cancellation되어도 `close()` 호출 횟수가 0인지, plugin-created client는 기존 `runtime.stop()`에서만 1회인지 확인한다. Spring custom client는 context close 이후 caller-owned client close 책임이 바뀌지 않는지 기존 bean test로 확인한다.

## Task 6: 문서와 API claim 동기화

**Files:**

- Modify: `README.md`
- Modify: `README.ko.md`
- Modify: `aws-ktor/README.md`
- Modify: `aws-ktor/README.ko.md`
- Modify: 두 operations interface KDoc

- [x] **Step 1: root README의 Spring Access Grants 설명을 갱신한다.**

  기존 raw-only 문장을 지원 작업 10개와 보류 작업 목록으로 교체한다. Spring은 `runtimeOnly("software.amazon.awssdk:s3control")`가 필요하다는 optional classpath 경계를 유지하고, custom bean/default fallback과 native client 사용 경계를 설명한다.

- [x] **Step 2: Ktor README의 plugin 설명을 갱신한다.**

  English/Korean 양쪽에서 `application.s3AccessGrants()`가 10개 관리 작업과 기존 5개 작업을 제공한다고 명시한다. Identity Center/prefix/resource-policy/paginator 작업은 native `S3ControlClient`로 계속 사용할 수 있지만 facade 밖이라는 점, caller-owned operations/client와 plugin-created client close 소유권을 유지한다는 점을 같은 구조로 적는다.

- [x] **Step 3: KDoc와 source-name parity를 검증한다.**

  두 interface의 한국어 KDoc에 각 메서드 목적, native request/response, default unsupported fallback, cancellation/error 투명성을 적는다. 같은 KDoc에 이번 facade의 지원 범위와 함께 `associateAccessGrantsIdentityCenter`, `dissociateAccessGrantsIdentityCenter`, `getAccessGrantsInstanceForPrefix`, `getAccessGrantsInstanceResourcePolicy`, `putAccessGrantsInstanceResourcePolicy`, `deleteAccessGrantsInstanceResourcePolicy`, paginator/Flow facade가 deferred되어 native SDK client 범위에 남는다는 경계를 명시한다. 아래 검사를 실행한다.

  ```bash
  for path in README.md README.ko.md aws-ktor/README.md aws-ktor/README.ko.md; do
    for symbol in \
      getDataAccess listCallerAccessGrants listAccessGrants \
      listAccessGrantsInstances listAccessGrantsLocations \
      createAccessGrant getAccessGrant deleteAccessGrant \
      createAccessGrantsInstance getAccessGrantsInstance deleteAccessGrantsInstance \
      createAccessGrantsLocation getAccessGrantsLocation \
      updateAccessGrantsLocation deleteAccessGrantsLocation \
      associateAccessGrantsIdentityCenter dissociateAccessGrantsIdentityCenter \
      getAccessGrantsInstanceForPrefix getAccessGrantsInstanceResourcePolicy \
      putAccessGrantsInstanceResourcePolicy deleteAccessGrantsInstanceResourcePolicy; do
      rg -q "$symbol" "$path"
    done
  done
  for path in \
    aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsOperations.kt \
    aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorOperations.kt; do
    for symbol in \
      createAccessGrant getAccessGrant deleteAccessGrant \
      createAccessGrantsInstance getAccessGrantsInstance deleteAccessGrantsInstance \
      createAccessGrantsLocation getAccessGrantsLocation \
      updateAccessGrantsLocation deleteAccessGrantsLocation; do
      rg -q "$symbol" "$path"
    done
  done
  node /Users/debop/.codex/skills/bluetape-writer/scripts/audit-korean-terms.mjs \
    README.md README.ko.md aws-ktor/README.md aws-ktor/README.ko.md \
    aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/S3AccessGrantsOperations.kt \
    aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/S3AccessGrantsKtorOperations.kt
  git diff --check
  ```

## Task 7: pre-change bytecode, ABI, module and static verification

**Files:**

- Modify root `build.gradle.kts` to register `verifyIssue707AccessGrantsLegacyBytecode`
- Create: `docs/superpowers/fixtures/issue-707/spring/LegacyS3AccessGrantsOperations.kt`
- Create: `docs/superpowers/fixtures/issue-707/ktor/LegacyS3AccessGrantsKtorOperations.kt`
- Create: `docs/superpowers/fixtures/issue-707/spring/LegacyS3AccessGrantsConsumer.kt`
- Create: `docs/superpowers/fixtures/issue-707/ktor/LegacyS3AccessGrantsKtorConsumer.kt`
- Generate: `build/consumer-fixtures/issue-707/` (ignored bytecode and temporary jars)
- Evidence: `.bluetape/evidence/issue-707/` via workflow helper, not committed source

- [x] **Step 1: pre-change interface jars and bytecode fixture를 만든다.**

  `develop` 기준의 isolated temporary worktree에서 `:bluetape4k-aws-spring-boot:jar`와 `:bluetape4k-aws-ktor:jar`를 만들고, 기존 5개 메서드만 구현한 fixture를 그 jars against compile한다. fixture bytecode에는 새 10개 메서드 override가 없어야 한다.

- [x] **Step 2: post-change classpath에서 legacy bytecode를 실행한다.**

  현재 feature branch의 new jars와 SDK jars를 classpath에 두고 pre-change fixture main/test를 실행한다. 기존 5개 메서드 호출은 정상 반환하고, 새 메서드 호출은 JVM default `UnsupportedOperationException`으로 끝나야 한다. source-recompiled fixture도 별도로 compile한다.

  Gradle task는 기존 consumer-fixture 패턴을 따라 두 module jar task와 fixture compile/run task를 하나의 명시적 verification task로 연결한다.

  ```kotlin
  val verifyIssue707AccessGrantsLegacyBytecode = tasks.register("verifyIssue707AccessGrantsLegacyBytecode") {
      description = "Verifies pre-change S3 Access Grants consumers against additive post-change APIs."
      group = "verification"
      dependsOn("compileIssue707AccessGrantsLegacyFixtures", "runIssue707AccessGrantsLegacyFixtures")
  }

  compatibilityCheck.configure {
      checks.add("verifyIssue707AccessGrantsLegacyBytecode")
      dependsOn(verifyIssue707AccessGrantsLegacyBytecode)
  }
  ```

  `compileIssue707AccessGrantsLegacyFixtures`는 `docs/superpowers/fixtures/issue-707/**`의 pre-change operations/consumers를 `build/consumer-fixtures/issue-707/**`로 컴파일하고, `runIssue707AccessGrantsLegacyFixtures`는 post-change module jars를 runtime classpath로 사용한다. Kotlin compile task는 `compilerOptions.jvmTarget.set(JvmTarget.JVM_25)`, `compilerOptions.freeCompilerArgs.add("-jvm-default=enable")`, 그리고 Step 1에서 만든 `build/consumer-fixtures/issue-707/pre-change-jars/*.jar`와 해당 SDK/coroutines dependencies만 `libraries` classpath로 설정한다. 현재 production jar는 pre-change compile classpath에 넣지 않는다. run task는 현재 feature branch의 `aws-spring-boot/build/libs/*.jar`와 `aws-ktor/build/libs/*.jar`, SDK/coroutines dependencies를 사용한다. 각 consumer main은 기존 5개 메서드가 정상 반환되는지 확인한 뒤, pre-change bytecode가 새 메서드 symbol을 직접 참조하지 않도록 `legacy.javaClass.getMethod("createAccessGrant", CreateAccessGrantRequest::class.java, Continuation::class.java).invoke(legacy, request, continuation)`을 호출한다. 여기서 `continuation`은 `EmptyCoroutineContext`를 사용한 `Continuation<Any?>` fixture이고, 호출은 `runBlocking` 내부 helper에서 수행한다. `InvocationTargetException.cause`가 payload 없는 `UnsupportedOperationException`인지 assertion하고, `javap -c -v` 결과의 legacy consumer constant pool/code에 새 method descriptor 직접 참조가 없는지 확인한다. 성공 시 `ISSUE-707-LEGACY-COMPATIBLE`를 출력한다.

  Step 1의 pre-change jar 생성과 Step 2의 task 실행은 다음 명령으로 연결한다.

  ```bash
  pre_change_worktree="$(mktemp -d "${TMPDIR:-/tmp}/issue-707-pre-change.XXXXXX")"
  git worktree add --detach "$pre_change_worktree" 07482e103545f4dbaf33afe2113808cf22943ad4
  (
    cd "$pre_change_worktree"
    ./gradlew :bluetape4k-aws-spring-boot:jar :bluetape4k-aws-ktor:jar --no-daemon
  )
  mkdir -p build/consumer-fixtures/issue-707/pre-change-jars
  cp "$pre_change_worktree"/aws-spring-boot/build/libs/*.jar build/consumer-fixtures/issue-707/pre-change-jars/
  cp "$pre_change_worktree"/aws-ktor/build/libs/*.jar build/consumer-fixtures/issue-707/pre-change-jars/
  git worktree remove --force "$pre_change_worktree"
  ./gradlew verifyIssue707AccessGrantsLegacyBytecode --no-daemon
  ```

  Expected: both consumers compile against the pre-change jars, link against post-change jars, print `ISSUE-707-LEGACY-COMPATIBLE`, and exit zero. The task fails closed if either pre-change jar, fixture class, expected message, old-method invocation, or default unsupported assertion is missing. The existing `compatibilityCheck` must list and depend on `verifyIssue707AccessGrantsLegacyBytecode`, so running the repository compatibility gate cannot silently omit this proof.

- [x] **Step 3: targeted/full/static verification을 순서대로 실행한다.**

  ```bash
  ./gradlew :bluetape4k-aws-spring-boot:test \
    --tests 'io.bluetape4k.aws.spring.s3.accessgrants.*' --no-daemon
  ./gradlew :bluetape4k-aws-ktor:test \
    --tests 'io.bluetape4k.aws.ktor.s3.accessgrants.*' --no-daemon
  ./gradlew :bluetape4k-aws-spring-boot:test \
    :bluetape4k-aws-ktor:test --no-daemon
  ./gradlew :bluetape4k-aws-spring-boot:detekt \
    :bluetape4k-aws-ktor:detekt --no-daemon
  ./gradlew :bluetape4k-aws-spring-boot:jar :bluetape4k-aws-ktor:jar --no-daemon
  ./gradlew verifyIssue707AccessGrantsLegacyBytecode --no-daemon
  ./gradlew compatibilityCheck --no-daemon
  ```

  `javap -public -s`로 두 interface의 old 5개 descriptor가 유지되고 새 10개 descriptor가 additive인지 비교한다. Gradle test XML에서 failure/error/skipped를 직접 읽고, skipped 또는 실패를 성공으로 기록하지 않는다.

- [x] **Step 4: 변경 범위와 dependency/lifecycle 불변을 검사한다.**

  ```bash
  git diff --name-only origin/develop --
  git diff --cached --name-only origin/develop --
  git diff --stat origin/develop --
  allowed_issue_707_path() {
    case "$1" in
      build.gradle.kts|README.md|README.ko.md|aws-ktor/README.md|aws-ktor/README.ko.md|\
      aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/*|\
      aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/*|\
      aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/*|\
      aws-ktor/src/test/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/*|\
      docs/superpowers/specs/2026-12-01-issue-707-s3-access-grants-management-design.md|\
      docs/superpowers/plans/2026-12-01-issue-707-s3-access-grants-management-plan.md|\
      docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-plan-review.md|\
      docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-review.md|\
      docs/superpowers/lessons/2026-12-01-issue-707-s3-access-grants-management.md|\
      docs/superpowers/fixtures/issue-707/*) return 0 ;;
      *) echo "unexpected path: $1" >&2; return 1 ;;
    esac
  }
  changed_paths="$({
    git diff --name-only origin/develop --
    git diff --cached --name-only origin/develop --
    git status --porcelain=v1 --untracked-files=all | sed -E 's/^.. //'
  } | sort -u)"
  while IFS= read -r changed_path; do
    test -z "$changed_path" || allowed_issue_707_path "$changed_path"
  done <<< "$changed_paths"
  rg -n 's3control' aws-spring-boot/build.gradle.kts aws-ktor/build.gradle.kts
  rg -n 'retry|backoff|delay\(|sleep|withContext|close\(' \
    aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants \
    aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants
  git diff --check
  ```

  Expected: 다음 명시적 allowlist 밖의 변경 경로가 없고 dependency scope, client lifecycle, retry policy가 변하지 않는다: `build.gradle.kts`, 두 operations/template source, 두 모듈의 access-grants test source, `README.md`, `README.ko.md`, `aws-ktor/README.md`, `aws-ktor/README.ko.md`, `docs/superpowers/specs/2026-12-01-issue-707-s3-access-grants-management-design.md`, 이 plan, `docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-plan-review.md`, `docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-review.md`, `docs/superpowers/lessons/2026-12-01-issue-707-s3-access-grants-management.md`, `docs/superpowers/fixtures/issue-707/**`. `build/consumer-fixtures/issue-707/**`와 `.bluetape/evidence/issue-707/**`는 generated/ignored 결과로만 남긴다.

## Task 8: 최종 review·lesson·checkpoint

**Files:**

- Create: `docs/superpowers/reviews/2026-12-01-issue-707-s3-access-grants-management-review.md`
- Create: `docs/superpowers/lessons/2026-12-01-issue-707-s3-access-grants-management.md`
- Modify: this plan’s checkboxes and review traceability

- [x] **Step 1: module slice별 final code review를 수행한다.**

  `aws-spring-boot`와 `aws-ktor`를 분리해 performance, stability, security, operator/Ops, developer/API, user/caller 관점의 P0/P1/P2/P3 결과를 기록한다. 변경된 public KDoc/README, classpath guard, caller-owned implementation, `-jvm-default=enable`, native response identity, cancellation/close, pre-change bytecode evidence를 통합 확인한다. P0/P1이 0이 아니면 해당 Task로 돌아가 수정하고 lane을 재실행한다.

- [x] **Step 2: lesson과 N/A를 기록한다.**

  새 dependency·real AWS/emulator·benchmark·release artifact·observability 변경이 없다는 근거, Ktor `api`와 Spring `compileOnly`의 차이, default unsupported fallback의 의도, pre-change bytecode 검증 한계를 한국어 lesson에 남긴다.

- [x] **Step 3: Lore checkpoint를 커밋하고 workflow evidence를 갱신한다.**

  각 커밋은 결정 이유, 제약, 거부한 대안, 테스트와 미검증 항목을 Korean Lore trailer로 기록한다. PR/merge는 이 승인 범위에서 수행하지 않는다.

## Traceability

| 승인 spec 요구사항 | 구현 계획 |
| --- | --- |
| 공통 10개 관리 작업과 정확한 Java/Kotlin 타입쌍 | Task 1, 2, 3, 4 |
| 기존 5개 API와 optional dependency 경계 유지 | Task 0, 2, 5, 7 |
| Spring one-shot async delegation과 `await()` | Task 1, 3, 5 |
| Ktor one-shot suspend delegation | Task 1, 4, 5 |
| nullable/unknown enum/exception/cancellation | Task 3, 4, 5 |
| caller-owned 구현 source/binary compatibility | Task 1, 2, 7 |
| Spring classpath/property guard | Task 0, 3, 5, 7 |
| Ktor plugin/client lifecycle ownership | Task 0, 4, 5, 7 |
| no facade retry/backoff/timeout and no sensitive logging | Task 3, 4, 5, 8 |
| root/Ktor EN/KO README와 Korean KDoc | Task 6, 8 |
| rollback/release/observability N/A | Task 0, 7, 8 |
| 보류 API는 native SDK 범위로 명시 | Task 6, 8 |

## 완료 정의

- [x] 계획 review에서 P0=0, P1=0이며 사용자 계획 승인을 받았다.
- [x] RED를 확인한 뒤 두 interface, 두 template, 두 모듈 테스트와 docs를 구현했다.
- [x] 10개 작업의 request 전달·response identity·one-shot 호출이 양 모듈에서 통과했다.
- [x] pre-change bytecode runtime과 post-change source fixture가 모두 통과했다.
- [x] nullable/unknown enum, native exception/`AccessDenied`, cancellation, retry count, close ownership 테스트가 통과했다.
- [x] Spring guard와 Ktor plugin lifecycle 회귀가 통과했다.
- [x] 네 README와 두 interface KDoc의 지원/보류 matrix가 source와 일치한다.
- [x] targeted/full module test, detekt, compatibility, jar/`javap`, terminology, diff-check 결과를 기록했다.
- [x] final review의 P0=0, P1=0, P2/P3 disposition과 Korean lesson이 기록됐다.
- [x] PR/merge는 별도 fresh approval 전까지 수행하지 않는다.
