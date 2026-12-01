# S3 Access Grants 관리 API parity 설계

## 문서 상태

- 이슈: [#707](https://github.com/bluetape4k/bluetape4k-aws/issues/707)
- 변경 유형: Type A 공개 API 확장
- 대상 모듈: `aws-spring-boot`, `aws-ktor`
- 기준 브랜치: `develop`
- 작업 브랜치: `feat/issue-707-access-grants-management-api`
- 범위: Java AWS SDK v2와 AWS Kotlin SDK의 공통 Access Grants 관리 작업을 기존 facade에 추가
- PR/병합: 이 설계와 구현 검증 범위에는 포함하지 않음

## 문제와 목표

현재 Spring Boot와 Ktor의 S3 Access Grants facade는 데이터 접근 및 조회 성격의
5개 작업만 제공한다. 관리자가 Access Grant, Access Grants Instance, Access
Grants Location을 생성·조회·갱신·삭제하려면 사용자가 각 SDK client와 native
request를 직접 호출해야 한다. README는 이 경계를 명시하고 있지만 두 모듈의
관리 API parity가 부족하다.

이번 변경의 목표는 두 facade에 동일한 의미의 선택된 관리 작업을 추가하고,
각 SDK의 native request/response 모델을 그대로 노출하는 것이다. Spring의
optional classpath와 caller-owned client/backoff 경계, Ktor plugin-owned
lifecycle 경계를 유지하며 별도 builder DSL이나 의존성을 만들지 않는다.

## 현재 구현과 근거

- 기존 facade 작업은 `getDataAccess`, `listCallerAccessGrants`,
  `listAccessGrants`, `listAccessGrantsInstances`, `listAccessGrantsLocations`다.
- Spring template은 `S3ControlAsyncClient` 호출 뒤 `.await()`를 사용한다.
- Ktor template은 native `S3ControlClient` suspend API를 직접 호출한다.
- 자동 구성·plugin은 기존 client 생성, backoff, close 흐름을 소유한다.
- Spring `aws-spring-boot`의 Java S3 Control SDK는 `compileOnly`, Ktor
  `aws-ktor`의 Kotlin S3 Control SDK는 public native model을 노출하므로
  `api`다. 이번 변경은 두 모듈의 기존 dependency 경계를 바꾸지 않는다.
- 기준 SDK는 Java `software.amazon.awssdk:s3control:2.57.7`, Kotlin
  `aws.sdk.kotlin:s3control:1.9.38`이다.
- 기준 테스트는 Spring 14개, Ktor 14개이며 실패·오류·skip은 0개였다.

설계 근거는 다음 source와 live/Gradle 확인 결과에 고정한다.

- Spring facade: `aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/accessgrants/`
  아래 operations, template, auto-configuration, properties와 해당 테스트
- Ktor facade: `aws-ktor/src/main/kotlin/io/bluetape4k/aws/ktor/s3/accessgrants/`
  아래 operations, template, plugin config/runtime와 해당 테스트
- dependency 경계: `aws-spring-boot/build.gradle.kts`의 `compileOnly`와
  `aws-ktor/build.gradle.kts`의 `api("aws.sdk.kotlin:s3control:$awsKotlinVersion")`
- SDK 작업·타입 확인: `dependencyInsight`와 Java `javap`/Kotlin SDK source
  jar를 기준 버전으로 조회한 결과
- 공개 범위와 후속 작업: 이슈 #707 본문, root와 Ktor의 한·영 README, 기존
  #227/#228 Access Grants 작업

## 작업 매트릭스

### 기존에 지원하는 작업

| 의미 | Java SDK | Kotlin SDK | 이번 변경 |
| --- | --- | --- | --- |
| 데이터 접근 조회 | `getDataAccess` | `getDataAccess` | 유지 |
| 호출자 grant 조회 | `listCallerAccessGrants` | `listCallerAccessGrants` | 유지 |
| grant 목록 | `listAccessGrants` | `listAccessGrants` | 유지 |
| instance 목록 | `listAccessGrantsInstances` | `listAccessGrantsInstances` | 유지 |
| location 목록 | `listAccessGrantsLocations` | `listAccessGrantsLocations` | 유지 |

### 이번에 추가하는 공통 관리 작업

| 의미 | Java 작업 | Java 타입쌍 | Kotlin 작업 | Kotlin 타입쌍 |
| --- | --- | --- | --- | --- |
| grant 생성 | `createAccessGrant` | `CreateAccessGrantRequest` → `CreateAccessGrantResponse` | `createAccessGrant` | `CreateAccessGrantRequest` → `CreateAccessGrantResponse` |
| grant 단건 조회 | `getAccessGrant` | `GetAccessGrantRequest` → `GetAccessGrantResponse` | `getAccessGrant` | `GetAccessGrantRequest` → `GetAccessGrantResponse` |
| grant 삭제 | `deleteAccessGrant` | `DeleteAccessGrantRequest` → `DeleteAccessGrantResponse` | `deleteAccessGrant` | `DeleteAccessGrantRequest` → `DeleteAccessGrantResponse` |
| instance 생성 | `createAccessGrantsInstance` | `CreateAccessGrantsInstanceRequest` → `CreateAccessGrantsInstanceResponse` | `createAccessGrantsInstance` | `CreateAccessGrantsInstanceRequest` → `CreateAccessGrantsInstanceResponse` |
| instance 단건 조회 | `getAccessGrantsInstance` | `GetAccessGrantsInstanceRequest` → `GetAccessGrantsInstanceResponse` | `getAccessGrantsInstance` | `GetAccessGrantsInstanceRequest` → `GetAccessGrantsInstanceResponse` |
| instance 삭제 | `deleteAccessGrantsInstance` | `DeleteAccessGrantsInstanceRequest` → `DeleteAccessGrantsInstanceResponse` | `deleteAccessGrantsInstance` | `DeleteAccessGrantsInstanceRequest` → `DeleteAccessGrantsInstanceResponse` |
| location 생성 | `createAccessGrantsLocation` | `CreateAccessGrantsLocationRequest` → `CreateAccessGrantsLocationResponse` | `createAccessGrantsLocation` | `CreateAccessGrantsLocationRequest` → `CreateAccessGrantsLocationResponse` |
| location 단건 조회 | `getAccessGrantsLocation` | `GetAccessGrantsLocationRequest` → `GetAccessGrantsLocationResponse` | `getAccessGrantsLocation` | `GetAccessGrantsLocationRequest` → `GetAccessGrantsLocationResponse` |
| location 갱신 | `updateAccessGrantsLocation` | `UpdateAccessGrantsLocationRequest` → `UpdateAccessGrantsLocationResponse` | `updateAccessGrantsLocation` | `UpdateAccessGrantsLocationRequest` → `UpdateAccessGrantsLocationResponse` |
| location 삭제 | `deleteAccessGrantsLocation` | `DeleteAccessGrantsLocationRequest` → `DeleteAccessGrantsLocationResponse` | `deleteAccessGrantsLocation` | `DeleteAccessGrantsLocationRequest` → `DeleteAccessGrantsLocationResponse` |

### 명시적으로 보류하는 작업

다음 작업은 이번 public facade에 추가하지 않는다.

- `associateAccessGrantsIdentityCenter`, `dissociateAccessGrantsIdentityCenter`
- `getAccessGrantsInstanceForPrefix`
- `getAccessGrantsInstanceResourcePolicy`,
  `putAccessGrantsInstanceResourcePolicy`,
  `deleteAccessGrantsInstanceResourcePolicy`
- paginator 전용 facade 또는 목록을 `Flow`로 재설계하는 변경

보류 사유는 Identity Center와 resource policy의 별도 보안·권한 계약,
prefix 의미론, paginator lifecycle을 먼저 정리해야 하며 이슈 #707의 공통
관리 parity보다 범위가 크기 때문이다. 필요하면 후속 이슈로 분리한다.

## 공개 API 계약

기존 `S3AccessGrantsOperations`와 `S3AccessGrantsKtorOperations` 인터페이스에
위 10개 메서드를 additive하게 추가한다. 별도 `Management` sub-interface,
generic dispatcher, builder DSL은 만들지 않는다. 각 메서드는 대응하는
native request 타입을 받고 native response 타입을 반환한다.

새 10개 메서드는 Kotlin/JVM default 메서드로 제공한다. 기존 caller-owned
구현체와 Spring custom bean이 새 메서드를 재정의하지 않아도 재컴파일할 수
있으며, 구현체가 해당 관리 작업을 지원하지 않는 상태에서 호출되면
민감한 request 값을 포함하지 않는 `UnsupportedOperationException`을
명시적으로 던진다. 기본 구현은 SDK client를 호출하지 않으며, Spring/Ktor의
제공 template만 10개 메서드를 override해 native SDK로 위임한다.

Spring template은 각 인터페이스 메서드마다 정확히 한 번
`s3ControlAsyncClient.<operation>(request).await()`를 호출한다. Ktor template은
각 메서드마다 정확히 한 번 `s3ControlClient.<operation>(request)`를 호출한다.
request를 재작성하거나 기본값을 임의로 주입하지 않으며 SDK의 validation과
오류 변환을 그대로 보존한다.

자동 구성과 Ktor plugin config/runtime에는 새로운 client lifecycle을 추가하지
않는다. 기존 property/classpath guard와 plugin-owned close 계약은 그대로
동작해야 한다.

생성·갱신·삭제를 포함한 모든 관리 호출은 facade가 retry, sleep, timeout,
deadline 조정 또는 backoff를 추가하지 않는다. caller가 구성한 client와 SDK의
재시도·deadline 설정을 그대로 사용하고, cancellation은 원래 coroutine/미래
경계로 전파한다. IAM 권한 판단은 caller credential, role/session, region,
endpoint와 AWS IAM에 남기며 `AccessDenied`를 fallback이나 권한 상승 없이
그대로 전파한다. request·credential·policy payload를 로그에 남기거나
예외 메시지에 덧붙이지 않는다.

## 데이터·오류·호환성 계약

- SDK request/response의 nullable 필드와 enum을 그대로 보존한다.
- 각 10개 타입쌍의 response에서 SDK가 nullable로 선언한 ARN·ID·위치·상태
  필드와 enum 필드에 대해 null 보존 및 unknown enum 전달을 contract test로
  연결한다. facade 전용 DTO로 재매핑하지 않는다.
- Java SDK enum의 `UNKNOWN_TO_SDK_VERSION`와 Kotlin SDK enum의 `SdkUnknown`을
  facade가 축약하거나 예외로 바꾸지 않는다.
- 응답의 nullable 값, ARN/ID 문자열, 위치 필드에 facade 수준의 추정값을
  넣지 않는다.
- `CompletableFuture.await()`의 cancellation과 원래 SDK exception 전파를
  유지한다. Ktor suspend 호출도 cancellation과 SDK exception을 감싸지 않는다.
- default fallback의 unsupported 오류는 request·credential·policy payload를
  포함하지 않고, native SDK 호출의 `AccessDenied`와 validation exception은
  변형하지 않는다.
- 기존 5개 메서드의 source/binary 의미를 바꾸지 않는다. 새 메서드 추가는
  facade consumer와 기존 custom implementor 모두에 additive해야 하며,
  JVM default fallback이 기존 구현체의 source/binary 호환성을 보존한다.
- 기존 구현체가 default fallback을 통해 새 작업을 지원하지 않음을 명확히
  알 수 있도록 `UnsupportedOperationException`을 그대로 전파한다. 새 관리
  작업을 사용하려는 caller는 template을 사용하거나 해당 메서드를 override해야
  한다.
- binary compatibility 주장은 두 단계로 검증한다. 먼저 기준 `develop`의
  pre-change interface jar에 기존 5개 메서드만 구현한 fixture를 컴파일하고,
  그 bytecode를 새 interface와 template이 포함된 post-change classpath에서
  로드해 기존 호출과 default unsupported 호출을 실행한다. 별도의 post-change
  source 재컴파일 fixture는 source compatibility를 검증한다.

문제 발생 시 새 10개 메서드의 호출을 중단하거나 구현 diff를 되돌릴 수
있으며, 기존 5개 API와 optional classpath는 계속 사용할 수 있어야 한다.
구현 전후 public ABI와 기존 테스트를 비교해 rollback 판정을 남긴다.

## 보안·lifecycle 경계

- facade가 IAM 정책, Identity Center 연결, S3 bucket policy를 생성하거나
  검증하지 않는다.
- facade는 authorization 우회나 보안 관련 기본값을 추가하지 않으며, 입력
  의미 검증과 권한 검증의 최종 주체는 native SDK와 AWS IAM이다.
- Spring client는 기존 자동 구성 소유권과 caller-owned backoff를 따른다.
- Ktor plugin이 만든 client는 plugin이 닫고, caller가 주입한 client는
  caller 소유로 남긴다.
- SDK 호출이 예외나 cancellation으로 종료돼도 caller-owned client는 닫지
  않으며, plugin-created client만 기존 runtime shutdown 경로에서 닫는다.
- real AWS/emulator 테스트는 기본 검증에 포함하지 않는다. request/response,
  classpath guard, lifecycle, cancellation 계약을 fake/mock client로 검증한다.

## 선택지와 결정

1. 기존 인터페이스에 10개 메서드를 직접 추가한다. 호출 경로가 짧고 기존
   facade 사용자가 같은 타입에서 읽기·관리 작업을 함께 사용할 수 있다.
2. 관리 전용 sub-interface를 추가한다. 분리는 명확하지만 자동 구성/template
   delegation과 consumer 타입 선택이 늘어나고 이번 작업의 parity 목표보다
   migration 부담이 커진다.
3. generic operation dispatcher를 추가한다. 표면 API는 작아지지만 native
   request/response 타입 안정성과 IDE discoverability가 약해진다.

결정은 1번이다. 이 결정은 사용자 승인된 설계이며, 보류 작업은 후속 범위로
남긴다.

## 실패 모드와 대응

| 위험 | 탐지 | 대응 |
| --- | --- | --- |
| 한쪽 SDK 작업명·모델 불일치 | SDK jar/source와 compile test | 양 SDK가 공통으로 제공하는 10개만 구현하고 matrix를 갱신 |
| delegation 누락 또는 중복 호출 | fake client invocation 검증 | 메서드별 정확히 한 번 호출하는 테스트 추가 |
| optional classpath 경계 손상 | Spring auto-config guard | service SDK 미존재 및 property 비활성 테스트 유지 |
| plugin client가 잘못 닫힘 | Ktor lifecycle test | plugin-created/caller-owned 두 경로의 close 횟수 검증 |
| nullable/unknown enum 손실 | request/response contract test | native 모델을 직접 반환하고 변환 레이어를 추가하지 않음 |

## 검증 기준 및 완료 정의

- 작업 매트릭스가 Java `2.57.7`와 Kotlin `1.9.38`의 실제 API와 일치한다.
- Spring/Ktor 인터페이스·template·fake 구현·테스트가 10개 작업을 일관되게
  다룬다.
- 새 메서드를 override하지 않고 기존 5개 메서드만 구현한 Spring/Ktor
  caller-owned legacy consumer fixture가 compile되고, default unsupported
  호출이 payload 없는 `UnsupportedOperationException`으로 끝난다.
- pre-change API로 컴파일된 동일 fixture bytecode가 post-change classpath에서
  로드·실행되고 기존 메서드 호출과 JVM default fallback이 정상 동작한다.
- 각 작업의 request 전달과 response 반환이 정확히 한 번 검증된다.
- nullable 필드, unknown enum, exception/cancellation 계약 테스트가 있다.
- mutating 호출에 facade 자체 retry/backoff/timeout이 없고 caller 설정과
  deadline/cancellation이 보존되는 테스트가 있다.
- Spring classpath/property guard와 Ktor plugin lifecycle 테스트가 통과한다.
- `AccessDenied`가 동일하게 전파되고 request·credential·policy payload가
  새 로그나 wrapped exception에 노출되지 않는 부정 보안 계약 테스트가 있다.
- 예외·cancellation 경로에서 caller-owned client close 횟수가 0이고,
  plugin-created client close가 기존 shutdown 경로에서만 1회임을 검증한다.
- `javap -public -s`와 기존 legacy consumer compile/runtime fixture로 두
  public interface의 additive ABI와 caller-owned injection을 확인한다.
- 다음 네 README의 한·영 설명이 관리 API 지원 범위와 보류 범위를 정확히
  반영한다: `README.md`, `README.ko.md`, `aws-ktor/README.md`,
  `aws-ktor/README.ko.md`. 두 public operations interface의 한국어 KDoc와
  새 10개 메서드 KDoc도 지원·default unsupported·보류 범위를 설명한다.
- 보류된 Identity Center/prefix/resource-policy/paginator 작업은 facade
  밖의 native SDK client로는 여전히 사용할 수 있고 이번 wrapper 범위가
  아니라는 점을 README에 명시한다.
- targeted tests, `detekt`, `git diff --check`, 해당 모듈 compile/test 및
  공개 API/ABI 점검 결과를 기록한다.
- real AWS/emulator 호출, IAM provisioning, 새 dependency, builder DSL은
  추가하지 않는다.

## 출시·운영 영향과 rollback 기준

이번 변경은 새 dependency, property, client, thread, retry 정책 또는
배포 artifact를 추가하지 않으므로 별도 운영 설정과 migration 절차는 없다.
새 facade 호출의 오류는 native SDK exception으로 관찰되며, 민감한 request
payload를 새 로그나 metric에 기록하지 않는다. 따라서 observability 변경은
N/A로 기록한다.

구현 검증에서 기존 5개 API의 ABI·targeted test가 유지되고 새 10개 호출의
contract test가 통과하면 release-ready로 판정한다. ABI 회귀, optional
classpath 손상, lifecycle 소유권 위반 또는 `AccessDenied` 변형이 발견되면
PR 전 새 메서드 diff를 되돌리고 기존 facade만 유지한다. CHANGELOG와
release-note에는 새 API가 실제 릴리스에 포함될 때만 Korean `추가` 항목을
기록하며, PR 단계에서는 release artifact 변경 없음으로 N/A를 남긴다.

## 범위 밖

IAM provisioning, Identity Center 리소스 생성, resource policy 설계,
S3 Vectors/object API, paginator/Flow facade, request-builder DSL, dependency
policy 변경, real AWS/emulator integration test, PR 생성·병합은 이 설계와
구현의 범위가 아니다.
