# bluetape4k-aws

[![CI](https://github.com/bluetape4k/bluetape4k-aws/actions/workflows/ci.yml/badge.svg)](https://github.com/bluetape4k/bluetape4k-aws/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin)](https://kotlinlang.org)
[![JVM](https://img.shields.io/badge/JVM-25-ED8B00?logo=openjdk)](https://openjdk.org)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

English | [한국어](./README.ko.md)

Current stable version: `1.1.0`

Current development line: `1.2.0-SNAPSHOT` on `develop`

![Bluetape4k AWS workbench](./docs/assets/aws-workbench.png)

Kotlin/JVM wrappers for **AWS Java SDK v2** and the **AWS Kotlin SDK**. The
repository adds coroutine-friendly APIs, Spring Boot 4 auto-configuration, and
Ktor 3 integration for bluetape4k services that need AWS without committing to
one application stack.

For task-oriented guidance, SDK and framework choices, lifecycle rules, and
runnable learning paths, use the [AWS manual](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/). This
README remains a repository overview; the manual is the detailed source of
truth.

---

## Project Purpose

`bluetape4k-aws` keeps AWS service access idiomatic for Kotlin services. It
bridges the Java SDK v2 async model, the AWS Kotlin SDK suspend model, Spring
Boot 4 auto-configuration, and Ktor 3 HTTP integration while leaving each
application free to choose the AWS SDK modules and runtime stack it actually
uses.

## What It Provides

- **Kotlin-first AWS clients** — coroutine adapters for Java SDK v2, native AWS
  Kotlin SDK helpers, and small DSL builders for request objects.
- **Service coverage** — DynamoDB, DynamoDB Streams, S3, S3 Tables, S3 Vectors, SES/SESv2, SNS, SQS, KMS,
  CloudWatch, CloudWatch Logs, EC2 IMDS, Kinesis, EventBridge, EventBridge
  Scheduler, Step Functions, Lambda, Bedrock Runtime, STS, RDS IAM, Secrets
  Manager, and Parameter Store.
- **Spring Boot 4 operations** — coroutine-oriented templates, repositories,
  listeners, opt-in lifecycle-aware SQS Observation, optional Spring Modulith
  SNS/SQS event externalization, and auto-configuration without depending on
  awspring. See the [storage and messaging manual](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-spring-boot/storage-and-messaging/).
- **Ktor 3 integration** — SigV4 signing, coroutine S3 access, SQS consumer
  runtime, EventBridge publishing, DynamoDB server repositories, EC2 IMDS
  helpers, selective Exposed JDBC health/readiness routes, and Ktor
  server/client examples.
- **Local integration testing** — Floci-first emulator wiring through
  Testcontainers, with explicit LocalStack fallback runs for coverage gaps.

<!-- README_VISUAL_OVERVIEW:START -->
## Overview Diagram

![Bluetape4k AWS overview diagram](docs/images/readme-diagrams/root-readme-overview-01.png)

## Module Composition Chart

![Bluetape4k AWS module composition chart](docs/images/readme-diagrams/root-readme-module-chart-01.png)
<!-- README_VISUAL_OVERVIEW:END -->

## Modules

| Module | Artifact | Description |
|---|---|---|
| `bluetape4k-aws-java` | `io.github.bluetape4k.aws:bluetape4k-aws-java` | AWS Java SDK v2 wrappers. Sync, async (`CompletableFuture`), and Coroutines extensions for DynamoDB, DynamoDB Streams, S3, S3 Tables, optional S3 Vectors, SES/v2, SNS, SQS, KMS, CloudWatch, CloudWatch Logs, Kinesis, EventBridge, EventBridge Scheduler, Step Functions, Lambda, Bedrock Runtime, STS, Secrets Manager, Parameter Store, and Java SDK-backed RDS IAM token helpers |
| `bluetape4k-aws-kotlin` | `io.github.bluetape4k.aws:bluetape4k-aws-kotlin` | AWS Kotlin SDK wrappers. Native `suspend` functions + DSL builders for DynamoDB, DynamoDB Streams, S3, S3 Tables, SES/v2, SNS, SQS, KMS, CloudWatch, CloudWatch Logs, Kinesis, EventBridge, EventBridge Scheduler, Step Functions, Lambda, Bedrock Runtime, STS, Secrets Manager, and Parameter Store |
| `bluetape4k-aws-exposed` | `io.github.bluetape4k.aws:bluetape4k-aws-exposed` | Shared Exposed JDBC database foundation for AWS-backed configuration. Provides database properties, RDS IAM authentication token support, Secrets Manager/Parameter Store source descriptors, Hikari-backed Exposed `Database` creation, and default/named database registry support |
| `bluetape4k-aws-spring-boot` | `io.github.bluetape4k.aws:bluetape4k-aws-spring-boot` | Spring Boot 4 auto-configuration for AWS services. Coroutines-native, no awspring dependency. Includes S3 Transfer Manager (`S3TransferTemplate`), optional S3 Access Grants through S3 Control, optional S3 Vectors operations, EventBridge operations, SES sender and JavaMail adapter, SNS HTTP(S) notification parsing (`SnsHttpMessageParser`) with MVC/WebFlux composed endpoint mappings, SQS listener support, optional Spring Modulith SNS/SQS event externalization, Kinesis operations, DynamoDB with optional DAX, CloudWatch/CloudWatch Logs with Micrometer snapshot publishing, EC2 IMDS metadata operations, KMS, Secrets Manager, and Parameter Store |
| `bluetape4k-aws-ktor` | `io.github.bluetape4k.aws:bluetape4k-aws-ktor` | Ktor 3 plugins with AWS SDK for Kotlin and Smithy Kotlin public APIs, SigV4 client plugin, coroutine-friendly S3 REST client, S3 Access Grants/Vectors, EventBridge, Kinesis, STS, SES v2, SNS, SQS, DynamoDB, IMDS, AWS-backed Exposed configuration, and selective JDBC health/readiness routes |
| `aws-ktor-dynamodb-examples` | not published | Ktor 3 DynamoDB repository example using the AWS Kotlin SDK plugin API, Floci-first tests, and shared `bluetape4k-ktor-*` helpers |
| `aws-ktor-s3-examples` | not published | Ktor 3 `S3KtorClient` examples using Smithy SigV4 and AWS Kotlin credentials for object routes, presigned URLs, config objects, and client-side encryption |
| `aws-ktor-sqs-examples` | not published | Floci-backed Ktor 3 consumer/runtime example using AWS Kotlin `SqsClient`, with manual ack/nack, retry-once redelivery, interceptors, and observer events |
| `aws-ktor-exposed-examples` | not published | Ktor 3 `AwsExposedPlugin` example with PostgreSQL Testcontainers, Exposed cursor pagination, and optional JDBC health/readiness routes |
| `aws-ktor-service-coverage-examples` | not published | Ktor 3 AWS Kotlin service-model examples for SES/v2, SNS, CloudWatch, CloudWatch Logs, Kinesis, and STS with injected operations for deterministic route tests |
| `aws-spring-boot-dynamodb-examples` | not published | Spring Boot 4 DynamoDB repository examples for coroutine service flows |
| `aws-spring-boot-s3-examples` | not published | Spring Boot 4 WebFlux examples for `S3Operations`/`S3CoroutinesTemplate`, presigned URLs, and optional KMS-backed client-side encryption; compiled, tested, and wired for Spring AOT |
| `aws-spring-boot-sqs-examples` | not published | Spring Boot 4 SQS/SNS fanout examples for `SqsOperations`, typed/manual-ack `@SqsListener`, retry, interceptor events, and Floci-first SNS subscriptions; compiled, tested, and wired for Spring AOT |
| `aws-spring-boot-exposed-examples` | not published | Spring Boot 4 MVC/Exposed example with typed cursor pagination, Spring Data Exposed 2.0.0 QBE/closed-projection SQL pushdown, and a `DynamicPropertyRegistry` Testcontainers bridge |

### Component Map

![AWS component map diagram](docs/images/readme-diagrams/bluetape4k-aws-components-04.png)

### Selected Cross-Module Service Coverage

![AWS service coverage chart](docs/images/readme-diagrams/bluetape4k-aws-service-coverage-chart-05.png)

This chart tracks established cross-module integrations. Core-client-only
services such as Bedrock Runtime are listed in the module table and module
READMEs.

### DynamoDB coordination (Issue #476)

The AWS Kotlin module also provides `DynamoDbDistributedLock` and
`DynamoDbMetadataStore` for bounded conditional coordination on a PK-only
DynamoDB table. Locks retain a monotonic `LockLease.fencingToken`, while
metadata supports logical expiry and conditional remove/replace operations.
The [AWS Kotlin manual](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-kotlin/#dynamodb-coordination)
documents the schema, lifecycle, and downstream fencing boundary. The contract
test uses FlociServer only:

```bash
./gradlew -Dbluetape4k.aws.emulator=floci --no-parallel --max-workers=1 \
  :bluetape4k-aws-kotlin:test --tests '*DynamoDbCoordinationFlociTest'
```

---

## Architecture

### Overview

![Overview diagram](docs/images/readme-diagrams/bluetape4k-aws-architecture-01.png)

### Three-Tier API (`bluetape4k-aws-java` module — Java SDK v2)

![Three-Tier API (bluetape4k-aws-java module — Java SDK v2) diagram](docs/images/readme-diagrams/bluetape4k-aws-architecture-02.png)

### Native Suspend (`bluetape4k-aws-kotlin` module — Kotlin SDK)

![Native Suspend (bluetape4k-aws-kotlin module — Kotlin SDK) diagram](docs/images/readme-diagrams/bluetape4k-aws-architecture-03.png)

---

## Requirements

- **JDK**: 25+
- **Kotlin**: 2.4+
- **Gradle**: 9.7.0 (checked-in Wrapper)

All published modules and external Java/Kotlin consumer fixtures target JDK
25. Consumers must run on JDK 25 or newer when using this release line.

---

## Installation

AWS service SDKs are declared as `compileOnly` in this library. Add only the service dependencies
you need at runtime. Import the central `bluetape4k-dependencies` BOM once; it
aligns this library and the supported AWS SDK artifacts, so consumers do not
select separate repository or SDK BOM versions.

Core Secrets Manager and Parameter Store helpers are intentionally thin SDK
wrappers. Spring Environment loading, JSON flattening, cache/refresh policies,
rotation orchestration, IAM/KMS policy management, and full all-pages
pagination abstractions remain in higher-level modules or application code.

### Using `bluetape4k-aws-java` (Java SDK v2 wrappers)

```kotlin
dependencies {
    implementation(platform("io.github.bluetape4k:bluetape4k-dependencies:<version>"))
    implementation("io.github.bluetape4k.aws:bluetape4k-aws-java")

    // Add the AWS Java SDK v2 services you use
    implementation("software.amazon.awssdk:dynamodb") // DynamoDB Streams is in this artifact
    implementation("software.amazon.awssdk:dynamodb-enhanced")
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:s3-transfer-manager")
    implementation("software.amazon.awssdk:s3vectors")
    implementation("software.amazon.awssdk:secretsmanager")
    implementation("software.amazon.awssdk:sqs")
    implementation("software.amazon.awssdk:ssm")
    implementation("software.amazon.awssdk:sns")
    implementation("software.amazon.awssdk:kms")
    implementation("software.amazon.awssdk:cloudwatch")
    implementation("software.amazon.awssdk:cloudwatchlogs")
    implementation("software.amazon.awssdk:kinesis")
    implementation("software.amazon.awssdk:eventbridge")
    implementation("software.amazon.awssdk:scheduler")
    implementation("software.amazon.awssdk:sfn")
    implementation("software.amazon.awssdk:lambda")
    implementation("software.amazon.awssdk:bedrockruntime")
    implementation("software.amazon.awssdk:rds")
    implementation("software.amazon.awssdk:sts")
}
```

> For Maven Central Snapshots, add the repository:
> ```kotlin
> repositories {
>     maven("https://central.sonatype.com/repository/maven-snapshots/")
> }
> ```

### Using `bluetape4k-aws-kotlin` (Kotlin SDK wrappers)

```kotlin
dependencies {
    implementation(platform("io.github.bluetape4k:bluetape4k-dependencies:<version>"))
    implementation("io.github.bluetape4k.aws:bluetape4k-aws-kotlin")

    // Add the AWS Kotlin SDK services you use
    implementation("aws.sdk.kotlin:dynamodb")
    implementation("aws.sdk.kotlin:dynamodbstreams")
    implementation("aws.sdk.kotlin:s3")
    implementation("aws.sdk.kotlin:secretsmanager")
    implementation("aws.sdk.kotlin:sqs")
    implementation("aws.sdk.kotlin:ssm")
    implementation("aws.sdk.kotlin:sns")
    implementation("aws.sdk.kotlin:kms")
    implementation("aws.sdk.kotlin:cloudwatch")
    implementation("aws.sdk.kotlin:kinesis")
    implementation("aws.sdk.kotlin:eventbridge")
    implementation("aws.sdk.kotlin:scheduler")
    implementation("aws.sdk.kotlin:sfn")
    implementation("aws.sdk.kotlin:lambda")
    implementation("aws.sdk.kotlin:bedrockruntime")
    implementation("aws.sdk.kotlin:sts")
}
```

### Using `bluetape4k-aws-spring-boot` (Spring Boot 4 auto-configuration)

```kotlin
dependencies {
    implementation(platform("io.github.bluetape4k:bluetape4k-dependencies:<version>"))
    implementation("io.github.bluetape4k.aws:bluetape4k-aws-spring-boot")

    // Add the AWS Java SDK v2 services you use at runtime.
    implementation("software.amazon.awssdk:dynamodb-enhanced")
    implementation("software.amazon.awssdk:cloudwatch")
    implementation("software.amazon.awssdk:cloudwatchlogs")
    implementation("software.amazon.awssdk:eventbridge")
    implementation("software.amazon.awssdk:imds")
    implementation("software.amazon.awssdk:kinesis")
    implementation("software.amazon.awssdk:kms")
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:s3vectors")
    implementation("software.amazon.awssdk:secretsmanager")
    implementation("software.amazon.awssdk:sns")
    implementation("software.amazon.awssdk:sqs")

    // Optional: only needed if you want the Spring Security TextEncryptor adapter.
    implementation("org.springframework.security:spring-security-crypto")
    implementation("software.amazon.awssdk:ssm")
}
```

Use this module when your application wants Spring-managed AWS clients and coroutine-friendly service
helpers. The library includes `micrometer-core` because Micrometer is a Spring Boot observability
baseline. When a `MeterRegistry` bean exists, SQS/S3 operation timers and SQS listener phase
timers are registered automatically with low-cardinality tags. It still does not pull every AWS SDK
service at runtime; add only the AWS SDK modules you actually use. Add
`software.amazon.awssdk:cloudwatch` and `software.amazon.awssdk:cloudwatchlogs` when using
CloudWatch helpers. Add `software.amazon.awssdk:imds` when using EC2 metadata helpers. For KMS, add
`software.amazon.awssdk:kms`. Add `software.amazon.awssdk:kinesis` when using Kinesis operations.
Add `software.amazon.awssdk:eventbridge` when using EventBridge operations.
Add `spring-security-crypto` only when you want to inject Spring Security's synchronous
`TextEncryptor`.

#### Spring Modulith SNS/SQS event externalization (since 1.0.0)

| Direction | Required runtime pieces | Delivery boundary |
| --- | --- | --- |
| SNS producer | Spring Modulith event publication/serialization, SNS SDK | The publication future follows the actual AWS publish result. |
| SQS producer | Spring Modulith event publication/serialization, SQS SDK | Logical target names; FIFO requires a routing key. |
| DIRECT SQS consumer | SQS SDK, registry, serializer, redrive policy | Local synchronous dispatch and claim completion precede acknowledgement. |
| SNS-to-SQS consumer | DIRECT pieces plus `sns-message-manager` and TopicArn allowlist | SNS source/signature verification precedes decode and claim. |

The root feature and each direction are opt-in. This minimal SNS producer setup
uses the root BOM already shown above and keeps coordinates versionless:

```kotlin
dependencies {
    implementation("org.springframework.modulith:spring-modulith-starter-jpa")
    implementation("org.springframework.modulith:spring-modulith-events-jackson")
    runtimeOnly("software.amazon.awssdk:sns")
}
```

```yaml
bluetape4k.aws.modulith.events:
  enabled: true
  producer.enabled: true
  targets.order-events:
    service: sns
    destination: order-events
```

The application must provide an `AwsModulithEventTypeRegistry` bean and route
Spring Modulith events to the logical alias `order-events`. Detailed dependency,
producer, DIRECT/SNS consumer, FIFO, back-off, diagnostics, rollout, and Floci
boundaries are in the
[storage and messaging](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-spring-boot/storage-and-messaging/#spring-modulith-snssqs-externalization-unreleaseddevelop),
[auto-configuration](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-spring-boot/auto-configuration/#modulith-event-auto-configuration-unreleaseddevelop),
and [runtime operations](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-spring-boot/runtime-operations/#modulith-event-runtime-operations-unreleaseddevelop)
manual chapters.

```yaml
bluetape4k:
  aws:
    kms:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      key-id: alias/app-secrets
      encryption-context:
        service: order-api
      data-key-cache:
        enabled: true
        max-size: 64
        ttl: PT5M
    s3:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      path-style-access-enabled: true
      presign:
        duration: PT15M
      config:
        region: ap-northeast-2
        endpoint-override: http://localhost:4566
        path-style-access-enabled: true
        refresh-interval: 30s
        sources:
          - name: app-s3-config
            bucket: order-config
            key: application.properties
            prefix: app
            format: properties
      client-side-encryption:
        enabled: true
        key-id: alias/app-s3
        encryption-context:
          service: order-api
    s3-vectors:
      enabled: true
      region: ap-northeast-2
    dynamodb:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      table-prefix: local-
    cloudwatch:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      namespace: OrderApi
      micrometer:
        enabled: true
    cloudwatch-logs:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      log-group-name: /aws/app/order-api
      log-stream-name: local
    eventbridge:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      default-event-bus-name: orders
    imds:
      enabled: true
      endpoint-mode: ipv4
      token-ttl: PT6H
      request-timeout: 1s
      retries: 0
    sqs:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      listener:
        max-messages: 10
        wait-time-seconds: 20
        concurrency: 2
        retry:
          max-attempts: 2
          initial-backoff: 100ms
          max-backoff: 2s
          multiplier: 2.0
          jitter-ratio: 0.2
    secrets-manager:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      sources:
        - name: app-secret
          secret-id: local/app
          prefix: app
    parameter-store:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      sources:
        - name: app-parameters
          path: /config/app
          prefix: app
          recursive: true
          with-decryption: true
    sns:
      region: ap-northeast-2
      endpoint-override: http://localhost:4566
      account-id: 123456789012
      allow-cross-account-topic-arn: false
      topic-arn-cache:
        enabled: true
        max-size: 256
        ttl: 5m
      topics:
        orders.fifo:
          fifo: true
          content-based-deduplication: true
          fifo-throughput-scope: message-group
```

KMS is intended for small secrets and key management, not for bulk payload encryption. Use
`KmsOperations.encrypt` directly for short values such as tokens, credentials, or configuration
secrets. For larger data, call `generateDataKey`, encrypt the payload locally with the plaintext data
key, and store the encrypted data key with the payload metadata. The built-in `DataKeyCache` can reuse
plaintext data keys briefly, but this is sensitive in-memory key material; keep the TTL and cache size
small. `generateDataKey` returns a caller-owned `KmsDataKey`; close it with `use` after local encryption,
and clear every `plaintext` array returned by the getter after use. `DataKeyCache.put` stores an independent
snapshot, while `get` returns a caller-owned snapshot. Custom cache implementations must preserve that
ownership contract and call `clear` at application shutdown when they retain plaintext keys. TTL expiry is
lazy, so an idle cache does not provide a strict memory-retention deadline. Spring calls `clear` when its
cache bean is destroyed, but in-flight KMS work can publish after that call; quiesce, cancel, or drain
KMS work before closing the application context. The cache does not permanently close or reject late puts.
`KmsOperations.decrypt` also returns a caller-owned plaintext array that should be cleared after use.

#### KMS Spring Boot Components

![KMS Spring Boot components](docs/images/readme-diagrams/bluetape4k-aws-kms-components-06.png)

#### KMS Encrypt / Decrypt Flow

![KMS encrypt and decrypt flow](docs/images/readme-diagrams/bluetape4k-aws-kms-flow-07.png)

---

## Usage

### S3 — Spring Boot Coroutines Template

```kotlin
import io.bluetape4k.aws.spring.s3.S3Operations
import io.bluetape4k.aws.spring.s3.S3TransferOperations
import java.nio.file.Path

class DocumentStorage(
    private val s3: S3Operations,
    private val transfer: S3TransferOperations,
) {
    suspend fun save(bucket: String, key: String, contents: String) {
        s3.upload(bucket, key, contents, contentType = "text/plain")
    }

    suspend fun read(bucket: String, key: String): String =
        s3.downloadText(bucket, key)

    suspend fun saveLargeFile(bucket: String, key: String, source: Path) {
        transfer.uploadFile(bucket, key, source)
    }
}
```

`S3Operations` covers small/common object operations, resources, listing, and
presigned URLs. `S3TransferOperations` is auto-configured only when
`software.amazon.awssdk:s3-transfer-manager` is on the classpath and is intended
for large files, multipart transfers, and transfer listeners. For CRT-backed
throughput tuning, add the AWS CRT runtime dependency and provide a CRT-backed
`S3AsyncClient`; the Spring auto-configuration reuses that client for transfer
manager construction.

#### S3 Access Grants

S3 Access Grants support is opt-in and uses the AWS SDK v2 S3 Control client.
Applications that enable it must add the runtime service dependency; otherwise
the auto-configuration backs off cleanly:

```kotlin
runtimeOnly("software.amazon.awssdk:s3control")
```

```yaml
bluetape4k:
  aws:
    s3:
      access-grants:
        enabled: true
        region: us-east-1
```

![S3 Access Grants components](docs/images/readme-diagrams/bluetape4k-aws-s3-access-grants-components-08.png)

![S3 Access Grants flow](docs/images/readme-diagrams/bluetape4k-aws-s3-access-grants-flow-09.png)

```kotlin
import io.bluetape4k.aws.spring.s3.accessgrants.S3AccessGrantsOperations
import software.amazon.awssdk.services.s3control.model.GetDataAccessRequest
import software.amazon.awssdk.services.s3control.model.Permission

class GrantedObjectAccess(
    private val accessGrants: S3AccessGrantsOperations,
) {
    suspend fun readCredentials(accountId: String, target: String) =
        accessGrants.getDataAccess(
            GetDataAccessRequest.builder()
                .accountId(accountId)
                .target(target)
                .permission(Permission.READ)
                .build()
        )
}
```

`S3AccessGrantsOperations` returns native AWS SDK request/response models for
the five read/data-access operations `getDataAccess`,
`listCallerAccessGrants`, `listAccessGrants`, `listAccessGrantsInstances`, and
`listAccessGrantsLocations`, plus the ten management operations
`createAccessGrant`, `getAccessGrant`, `deleteAccessGrant`,
`createAccessGrantsInstance`, `getAccessGrantsInstance`,
`deleteAccessGrantsInstance`, `createAccessGrantsLocation`,
`getAccessGrantsLocation`, `updateAccessGrantsLocation`, and
`deleteAccessGrantsLocation`. The Spring template delegates each call once to
the `S3ControlAsyncClient`; it adds no retry, timeout, request rewriting, or
exception wrapping. Caller-owned implementations may keep implementing only the
original five methods: the new methods are JVM-default methods that fail with a
payload-free `UnsupportedOperationException` until the implementation opts in.

Identity Center association (`associateAccessGrantsIdentityCenter`,
`dissociateAccessGrantsIdentityCenter`), prefix lookup
(`getAccessGrantsInstanceForPrefix`), resource-policy operations
(`getAccessGrantsInstanceResourcePolicy`, `putAccessGrantsInstanceResourcePolicy`,
`deleteAccessGrantsInstanceResourcePolicy`), and paginator/Flow facades remain
available through the native `S3ControlClient` or `S3ControlAsyncClient` when
needed; they are intentionally outside this facade's supported operation set.

### DynamoDB — Spring Boot Coroutine Repository

The Spring Boot integration wires the async clients and table-name resolver, but
the repository still owns the entity schema, key mapping, and table lifecycle.

![DynamoDB coroutine repository components](docs/images/readme-diagrams/bluetape4k-aws-dynamodb-components-10.png)

```kotlin
import io.bluetape4k.aws.spring.dynamodb.AbstractCoroutinesDynamoDbRepository
import io.bluetape4k.aws.spring.dynamodb.DynamoDbTableNameResolver
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedAsyncClient
import software.amazon.awssdk.enhanced.dynamodb.Key

class OrderRepository(
    enhancedClient: DynamoDbEnhancedAsyncClient,
    tableNameResolver: DynamoDbTableNameResolver,
) : AbstractCoroutinesDynamoDbRepository<OrderDocument, OrderId>(
    enhancedClient = enhancedClient,
    tableNameResolver = tableNameResolver,
    entityClass = OrderDocument::class.java,
) {
    override val tableName: String = "orders"

    override fun keyFromId(id: OrderId): Key =
        Key.builder().partitionValue(id.orderId).sortValue(id.createdAt).build()
}
```

![DynamoDB coroutine repository flow](docs/images/readme-diagrams/bluetape4k-aws-dynamodb-flow-11.png)

`aws-spring-boot` does not create DynamoDB tables automatically. Create tables
through migrations, deployment automation, or explicit test setup so schema
changes remain visible.

DynamoDB Accelerator (DAX) is optional and requires the DAX runtime dependency
in the consuming application:

```kotlin
runtimeOnly("software.amazon.dax:amazon-dax-client:2.0.9")
```

```yaml
bluetape4k:
  aws:
    dynamodb:
      region: us-east-1
      dax:
        enabled: true
        url: dax://orders-cache.abc123.dax-clusters.us-east-1.amazonaws.com
        connect-timeout: 1s
        request-timeout: 1s
        idle-timeout: 30s
```

When DAX is enabled, `DynamoDbEnhancedAsyncClient` is still the repository entry
point, but it is backed by the DAX `DynamoDbAsyncClient`. Use DAX only with real
AWS DAX clusters; LocalStack, Floci, and DynamoDB Local remain emulator/test
paths and do not model DAX cache consistency or latency behavior.

### CloudWatch — Spring Boot Metrics and Logs

CloudWatch metrics, CloudWatch Logs, and Micrometer snapshot publishing use
separate operation surfaces. The Micrometer helper reads an existing registry
only when application code explicitly publishes a snapshot.

![CloudWatch metrics and logs components](docs/images/readme-diagrams/bluetape4k-aws-cloudwatch-components-12.png)

```kotlin
import io.bluetape4k.aws.cloudwatch.model.metricDatumOf
import io.bluetape4k.aws.cloudwatch.model.cloudwatchlogs.inputLogEventOf
import io.bluetape4k.aws.spring.cloudwatch.CloudWatchLogsOperations
import io.bluetape4k.aws.spring.cloudwatch.CloudWatchMeterPublishingOperations
import io.bluetape4k.aws.spring.cloudwatch.CloudWatchOperations
import software.amazon.awssdk.services.cloudwatch.model.StandardUnit

class OrderObservability(
    private val cloudWatch: CloudWatchOperations,
    private val cloudWatchLogs: CloudWatchLogsOperations,
    private val meters: CloudWatchMeterPublishingOperations,
) {
    suspend fun processed(orderId: String) {
        cloudWatch.putMetricDatum(metricDatumOf("OrderProcessed", 1.0, StandardUnit.COUNT))
        cloudWatchLogs.putLogEvents(
            listOf(inputLogEventOf(System.currentTimeMillis(), "processed order=$orderId"))
        )
        meters.publishMeter("orders.processed")
    }
}
```

![CloudWatch publish flow](docs/images/readme-diagrams/bluetape4k-aws-cloudwatch-flow-13.png)

The Micrometer helper is registered only when a `MeterRegistry` bean exists. It
publishes explicit snapshots through `CloudWatchOperations` and does not replace
scheduled Micrometer registry publication. SQS/S3 Micrometer adapters also use
the application `MeterRegistry` when present: SQS send/receive/listener phases
and S3 upload/download/delete/list/presign operations are timed without adding
queue URLs, message IDs, object keys, or receipt handles as default tags.

For scheduled native CloudWatch publication, add
`runtimeOnly("io.micrometer:micrometer-registry-cloudwatch2")` to the application
and opt in explicitly:

```yaml
bluetape4k:
  aws:
    cloudwatch:
      namespace: OrderApi
      micrometer:
        registry:
          enabled: true
          step: 1m
          batch-size: 20
          read-timeout: 10s
          common-tags: { application: order-api }
          filters:
            includes: ["orders.", "http.server.requests"]
            excludes: ["jvm."]
```

The native registry is disabled by default and backs off for an existing
`MeterRegistry` or `CompositeMeterRegistry`. It reuses the shared AWS client,
uses `storageResolution=1` for steps below one minute, and keeps close waits
bounded by the configured batch count and `read-timeout`. Empty `includes`
allows all meters, so keep tags low-cardinality and free of secrets or request
identifiers. Use HTTPS in production, grant only `cloudwatch:PutMetricData`, and
inspect `--debug` condition output when the optional registry dependency is not
present.

### EC2 IMDS — Spring Boot Metadata Operations

Spring Boot auto-configuration and the Ktor plugin share the same passive
metadata contract: setup creates a facade, and IMDS is contacted only when an
operation is invoked.

![EC2 IMDS access surfaces](docs/images/readme-diagrams/bluetape4k-aws-imds-components-14.png)

```kotlin
import io.bluetape4k.aws.spring.imds.ImdsOperations

class InstanceMetadataReporter(
    private val imds: ImdsOperations,
) {
    suspend fun describe(): String {
        val instanceId = imds.instanceId()
        val region = imds.region()
        val zone = imds.availabilityZone()

        return "$instanceId in $region/$zone"
    }
}
```

`ImdsOperations` is passive during Spring startup and calls IMDS only when an
operation is invoked. Each call is bounded by `bluetape4k.aws.imds.request-timeout`.
Use it for EC2 instance metadata, not as a replacement for `DefaultCredentialsProvider`
or EKS/IRSA web identity credentials. The helper exposes IAM role names only and
does not expose temporary credential documents.

### EC2 IMDS — Ktor Plugin

```kotlin
import io.bluetape4k.aws.ktor.imds.ImdsKtorPlugin
import io.bluetape4k.aws.ktor.imds.imds
import io.ktor.server.application.Application
import io.ktor.server.application.install
import java.time.Duration

fun Application.module() {
    install(ImdsKtorPlugin) {
        requestTimeout = Duration.ofSeconds(1)
    }
}

suspend fun Application.instanceSnapshot(): Map<String, String> =
    mapOf(
        "instanceId" to imds().instanceId(),
        "region" to imds().region(),
        "availabilityZone" to imds().availabilityZone(),
    )
```

![EC2 IMDS metadata flow](docs/images/readme-diagrams/bluetape4k-aws-imds-flow-15.png)

Add `software.amazon.awssdk:imds` when using the Ktor IMDS plugin. Installing
the plugin does not call IMDS; metadata is read only when `ImdsKtorOperations`
methods are invoked. The helper exposes IAM role names only and does not expose
temporary credential documents.

### Secrets Manager and Parameter Store — Environment Sources

Secrets Manager and SSM Parameter Store sources are loaded during Spring
Environment post-processing, before normal `@ConfigurationProperties` binding.
No remote lookup is performed unless at least one source is configured.

![Secrets Manager and Parameter Store environment sources](docs/images/readme-diagrams/bluetape4k-aws-env-sources-components-16.png)

```kotlin
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("app.db")
data class DatabaseSettings(
    val username: String,
    val password: String,
)
```

For a JSON secret such as `{"db":{"username":"scott","password":"tiger"}}`
with `prefix: app`, the properties become `app.db.username` and
`app.db.password`. For Parameter Store path `/config/app/db/password` with
`path: /config/app` and `prefix: app`, the property becomes `app.db.password`.
When `refresh-interval` is configured, the loaded property source refreshes on
read and keeps the last good values if a refresh fails.

![Secrets Manager and Parameter Store property key mapping](docs/images/readme-diagrams/bluetape4k-aws-env-sources-flow-17.png)

### Exposed Database Settings from Environment Sources

`AwsExposedAutoConfiguration` can create the Exposed registry from values that
Secrets Manager or Parameter Store have already published into the Spring
Environment. The Exposed resolver does not create a second AWS client path; it
uses the `secret-source` or `parameter-source` descriptor prefix to read
connection fields such as `url`, `driver-class-name`, `username`, and
`password`.

```yaml
bluetape4k:
  aws:
    secrets-manager:
      region: ap-northeast-2
      sources:
        - name: orders-db
          secret-id: prod/orders/database
          prefix: orders.db
    exposed:
      default-database:
        secret-source:
          source-id: prod/orders/database
          prefix: orders.db
        pool:
          maximum-pool-size: 10
```

The secret payload can then provide the database fields:

```json
{
  "url": "jdbc:postgresql://orders.cluster.local:5432/orders",
  "driver-class-name": "org.postgresql.Driver",
  "username": "orders",
  "password": "change-me"
}
```

Direct `bluetape4k.aws.exposed.default-database.*` properties still work for
local and test profiles. Source descriptor values overlay only keys that exist
under the descriptor prefix, and optional descriptors leave existing settings
unchanged when the source is absent.

### Exposed 2.0.0 examples

The two Exposed example modules exercise the current
`bluetape4k-exposed` `2.0.0` APIs while keeping AWS configuration,
transaction, and resource-lifecycle boundaries explicit. They are not
published and use PostgreSQL Testcontainers without requiring AWS credentials.

| Example | Demonstrated contract | Guide |
|---|---|---|
| `aws-ktor-exposed-examples` | `ExposedCursorPage<OrderRecord, Long>` cursor pagination with an optional `customerId` filter and no count query; opt-in `/healthz/exposed` liveness and `/readyz/exposed` JDBC `SELECT 1` readiness using only the Exposed core/JDBC artifacts | [Ktor Exposed example](examples/aws-ktor-exposed-examples/README.md) |
| `aws-spring-boot-exposed-examples` | Cursor pagination plus Spring Data Exposed 2.0.0 Query by Example with `OrderSummaryProjection` closed-projection SQL pushdown; `DynamicPropertyRegistry` maps Testcontainers properties into the AWS database prefix | [Spring Boot Exposed example](examples/aws-spring-boot-exposed-examples/README.md) |

Run the focused example tests sequentially when sharing Docker resources:

```bash
./gradlew :aws-ktor-exposed-examples:test
./gradlew :aws-spring-boot-exposed-examples:test
```

### SQS — Spring Boot Coroutines Template and Listener

SQS auto-configuration separates the coroutine operations surface from the
listener runtime. Listener methods can use raw payloads, Jackson-converted
payloads, and optional manual acknowledgement.

![SQS Spring Boot runtime](docs/images/readme-diagrams/bluetape4k-aws-sqs-components-18.png)

```kotlin
import io.bluetape4k.aws.spring.sqs.SqsListener
import io.bluetape4k.aws.spring.sqs.SqsAcknowledgement
import io.bluetape4k.aws.spring.sqs.SqsOperations

data class OrderEvent(val id: String, val total: Long)

class OrderQueue(
    private val sqs: SqsOperations,
) {
    suspend fun send(queueUrl: String, payload: String) {
        sqs.send(queueUrl, payload)
    }

    @SqsListener("\${orders.queue-url}")
    suspend fun handle(body: String) {
        // Make handlers idempotent; failed messages are not deleted automatically.
        process(body)
    }

    @SqsListener("\${orders-json.queue-url}")
    suspend fun handle(event: OrderEvent, acknowledgement: SqsAcknowledgement) {
        process(event)
        acknowledgement.acknowledge()
    }
}
```

![SQS listener flow](docs/images/readme-diagrams/bluetape4k-aws-sqs-flow-19.png)

Typed listener payloads are enabled by a `SqsMessageConverter`; a Jackson 3
converter is auto-registered when an `ObjectMapper` bean is present. Declaring
`SqsAcknowledgement` switches the listener to manual acknowledgement. Listener
retry, backoff, jitter, and `SqsListenerInterceptor` hooks cover production
redelivery and observability scenarios.

#### SQS Extended Client

The opt-in Extended Client keeps messages up to the configured threshold inline
and stores larger payloads in S3 behind an authenticated pointer. Enable the
consumer and complete a drain before enabling producer offload:

```yaml
bluetape4k:
  aws:
    sqs:
      extended:
        enabled: true
        producer-enabled: true
        consumer-enabled: true
        default-queue-urls:
          - https://sqs.ap-northeast-2.amazonaws.com/123456789012/orders
        default-policy:
          bucket: orders-extended-payloads
          key-prefix: bluetape4k/sqs/orders
          offload-threshold-bytes: 262144
          max-offload-payload-bytes: 67108864
          orphan-retention-hours: 168
          delete-on-ack: false
          pointer-signing-key-ref: default
```

Use `SqsExtendedClientOperations` with an idempotency key and acknowledge the
same identity-bound `SqsExtendedReceivedMessage` instance. The safe Jackson 3
module omits raw AWS models, pointer location/signature, receipt handles, and
cleanup handles. This pointer format is not restored by a plain `@SqsListener`
or the AWS Java Extended Client. Rollback waits for drain and two empty
visibility-window probes, verifies redrive/DLQ and retention gates, and leaves
the legacy consumer stopped on `ROLLBACK_BLOCKED`.

The four low-cardinality counters never use queue URL, bucket/key, payload, or
diagnostic code as tags. External publisher latency/cleanup telemetry and
heap/throughput measurements remain tracked in follow-up issue #515.

When an SNS topic fans out to SQS, the default Jackson converter recognizes the
SNS `Notification` envelope. A listener can receive a typed
`SnsNotification<OrderEvent>` and access the SNS subject, topic ARN, timestamp,
signature metadata, SNS message attributes, and original `SqsReceivedMessage`:

```kotlin
import io.bluetape4k.aws.spring.sqs.SnsNotification

@SqsListener("\${orders.queue-url}")
suspend fun handle(notification: SnsNotification<OrderEvent>) {
    process(notification.message)
    val topicArn = notification.topicArn
    val sqsGroup = notification.sqs.messageGroupId
}
```

Non-SNS bodies retain the existing SQS conversion path. A malformed
`Notification` falls back to that path by default; use
`SnsMalformedEnvelopeStrategy.THROW` when the listener must reject malformed
envelopes. `SnsNotification.rawEnvelope` is preserved by default and can be
disabled when the original JSON is not needed.

### KMS — Spring Boot Coroutines Encryptor

KMS support is centered on `KmsOperations`. Auto-configuration registers the SDK
client, coroutine encryptor, bounded data-key cache, explicit field encryption
codec, and optional Spring Security `TextEncryptor` adapter.

![KMS Spring Boot support map](docs/images/readme-diagrams/bluetape4k-aws-kms-components-20.png)

```kotlin
import io.bluetape4k.aws.spring.kms.KmsOperations
import java.util.Base64

class SecretVault(
    private val kms: KmsOperations,
) {
    suspend fun protectToken(token: String): String {
        val ciphertext = kms.encrypt(
            plaintext = token.encodeToByteArray(),
            encryptionContext = mapOf("purpose" to "api-token"),
        )
        return Base64.getEncoder().encodeToString(ciphertext)
    }

    suspend fun revealToken(encodedCiphertext: String): String {
        val plaintext = kms.decrypt(
            ciphertext = Base64.getDecoder().decode(encodedCiphertext),
            encryptionContext = mapOf("purpose" to "api-token"),
        )
        return try {
            plaintext.decodeToString()
        } finally {
            plaintext.fill(0)
        }
    }
}
```

![KMS operations flow](docs/images/readme-diagrams/bluetape4k-aws-kms-flow-21.png)

The encryption context is authenticated metadata. Use the same context for decrypt that you used for
encrypt, and put stable identifiers such as `service`, `tenant`, or `purpose` in it. Do not put
secrets in the context because AWS logs and policies may expose it.

### KMS — Spring Security `TextEncryptor`

```kotlin
import org.springframework.security.crypto.encrypt.TextEncryptor

class PropertyProtector(
    private val textEncryptor: TextEncryptor,
) {
    fun encrypt(value: String): String =
        textEncryptor.encrypt(value)

    fun decrypt(value: String): String =
        textEncryptor.decrypt(value)
}
```

`TextEncryptor` is synchronous, so this adapter is best for short administrative flows or startup-time
secret handling. Prefer `KmsOperations` in coroutine services.

### SNS — AWS SDK wrappers

The low-level `bluetape4k-aws-java` extensions keep AWS SDK responses and exceptions visible while
validating the topic ARN, entry IDs, duplicate IDs, and the ten-entry `PublishBatch` limit. The sync,
`CompletableFuture`, and coroutine APIs share the same request model; the AWS Kotlin SDK wrapper
provides the native suspend equivalent.

```kotlin
import io.bluetape4k.aws.sns.model.publishBatchRequestEntryOf
import io.bluetape4k.aws.sns.model.publishBatchRequestOf
import io.bluetape4k.aws.sns.publishBatch
import io.bluetape4k.aws.sns.publishBatchAsync
import io.bluetape4k.aws.sns.publishBatchSuspend

val javaEntries = listOf(
    publishBatchRequestEntryOf(id = "order-001", message = "created"),
)
val request = publishBatchRequestOf(topicArn, javaEntries)

val syncResponse = snsClient.publishBatch(topicArn, javaEntries)
val futureResponse = snsAsyncClient.publishBatchAsync(request)
val suspendResponse = snsAsyncClient.publishBatchSuspend(request)
```

The AWS Kotlin SDK wrapper uses its native request-entry model:

```kotlin
import io.bluetape4k.aws.kotlin.sns.model.publishBatchRequestEntryOf
import io.bluetape4k.aws.kotlin.sns.publishBatch

val kotlinEntries = listOf(
    publishBatchRequestEntryOf(id = "order-001", message = "created"),
)
val kotlinResponse = kotlinSnsClient.publishBatch(topicArn, kotlinEntries)
```

Each raw response can contain both successful and failed entries, so reconcile by entry ID. These
wrappers do not retry or roll back a partial send; cancellation is propagated (and the Java coroutine
extension cancels its underlying future). FIFO group/deduplication fields and an external idempotency
key remain caller responsibilities. Use the Spring wrapper below when a redacted transport/protocol
exception boundary is preferred.

### SNS — Spring Boot Coroutines Template

SNS support centers on `SnsOperations`: create standard or FIFO topics, publish
topic messages, publish direct SMS messages, and confirm HTTP endpoint
subscriptions after the application verifies trust.

![SNS Spring Boot support map](docs/images/readme-diagrams/bluetape4k-aws-sns-components-22.png)

```kotlin
import io.bluetape4k.aws.spring.sns.SnsOperations
import io.bluetape4k.aws.spring.sns.SnsHttpMessageParser
import io.bluetape4k.aws.spring.sns.SnsHttpMessageType
import io.bluetape4k.aws.spring.sns.SnsPublishRequest
import io.bluetape4k.aws.spring.sns.SnsPublishBatchEntry
import io.bluetape4k.aws.spring.sns.SnsPublishBatchRequest
import io.bluetape4k.aws.spring.sns.SnsBatchExecutionOptions
import io.bluetape4k.aws.spring.sns.SnsSmsRequest
import io.bluetape4k.aws.spring.sns.SnsSmsType

class OrderTopic(
    private val sns: SnsOperations,
) {
    suspend fun publish(topicArn: String, payload: String): String {
        val response = sns.publish(
            SnsPublishRequest(
                topicArn = topicArn,
                message = payload,
            )
        )
        return response.messageId()
    }

    suspend fun sendSms(phoneNumber: String, text: String): String =
        sns.publishSms(
            SnsSmsRequest(
                phoneNumber = phoneNumber,
                message = text,
                smsType = SnsSmsType.TRANSACTIONAL,
                senderId = "BLUETAPE",
            )
        ).messageId()

    suspend fun handleHttpEndpoint(body: String, messageTypeHeader: String?) {
        val message = SnsHttpMessageParser.parse(body, messageTypeHeader)
        // Verify Signature, SigningCertURL, SignatureVersion, and expected TopicArn here.
        when (message.type) {
            SnsHttpMessageType.SUBSCRIPTION_CONFIRMATION,
            SnsHttpMessageType.UNSUBSCRIBE_CONFIRMATION -> sns.confirmSubscription(message)
            SnsHttpMessageType.NOTIFICATION -> processNotification(message.message)
        }
    }

    private fun processNotification(message: String) = Unit
}
```

#### SNS HTTP endpoint annotations

The Spring Boot module also provides composed mappings for SNS HTTP(S) delivery. The
three mappings accept `POST` requests with the matching
`x-amz-sns-message-type` header and return `204 No Content`. MVC and WebFlux
controllers, including Kotlin `suspend` handlers, can resolve the parsed envelope
from one bounded, replayable request body:

The endpoint adapter requires the AWS SNS service SDK at runtime, including for
notification-only mappings, because the public `NotificationStatus` contract
returns `ConfirmSubscriptionResponse`. Add `software.amazon.awssdk:sns` to the
consumer runtime; the auto-configuration backs off when that SDK is absent.

```kotlin
import io.bluetape4k.aws.spring.sns.SnsHttpMessage
import io.bluetape4k.aws.spring.sns.annotation.endpoint.NotificationMessageMapping
import io.bluetape4k.aws.spring.sns.annotation.endpoint.NotificationSubscriptionMapping
import io.bluetape4k.aws.spring.sns.annotation.endpoint.NotificationUnsubscribeConfirmationMapping
import io.bluetape4k.aws.spring.sns.annotation.handlers.NotificationMessage
import io.bluetape4k.aws.spring.sns.annotation.handlers.NotificationSubject
import io.bluetape4k.aws.spring.sns.handlers.NotificationStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class SnsHttpController {
    @NotificationMessageMapping(path = ["/sns/notifications"])
    suspend fun notification(
        @NotificationMessage payload: OrderPayload,
        @NotificationSubject subject: String?,
    ) {
        // Process idempotently; SNS may redeliver a notification.
    }

    @NotificationSubscriptionMapping(path = ["/sns/subscriptions"])
    suspend fun subscription(status: NotificationStatus) {
        // Confirmation is explicit; the adapter never calls AWS automatically.
        status.confirmSubscription()
    }

    @NotificationUnsubscribeConfirmationMapping(path = ["/sns/unsubscriptions"])
    fun unsubscribe(status: NotificationStatus) {
        // Unsubscribe confirmation is also explicit.
    }

    @NotificationMessageMapping(path = ["/sns/raw"])
    fun raw(@io.bluetape4k.aws.spring.sns.annotation.handlers.NotificationRawMessage message: SnsHttpMessage) {
        // The raw envelope is available when no typed payload is needed.
    }
}

class OrderPayload {
    var orderId: String = ""
}
```

The adapter is fail-closed by default. Configure the expected topic ARN and keep
the existing SNS verifier enabled before accepting traffic:

```yaml
bluetape4k:
  aws:
    sns:
      http-endpoints:
        enabled: true
        verification-required: true
        allow-structural-only: false
        expected-topic-arns:
          - arn:aws:sns:us-west-2:123456789012:orders
```

An empty allowlist rejects requests with `403`, and a missing verifier rejects
requests with `503`; neither path invokes the handler. SNS commonly sends the
outer HTTP body as `text/plain`, which is accepted. A non-`String`
`@NotificationMessage` parameter requires the envelope attribute
`MessageAttributes.contentType=application/json`; malformed JSON, signature,
header/type, and size failures return `400` before handler invocation.

`SnsHttpMessageVerifier` keeps `software.amazon.awssdk:sns-message-manager` as a
`compileOnly` dependency, so applications must add it at runtime when signature
verification is enabled. Certificate-fetch timeout and retry ownership remains
with the AWS SDK message manager/application client configuration; this adapter
does not retry rejected HTTP deliveries or handler invocations.

`NotificationUnsubscribeConfirmationMapping` covers the unsubscribe confirmation
message. It is intentionally separate from `NotificationSubscriptionMapping`,
and both expose `NotificationStatus` for an explicit `confirmSubscription()` call.
For a temporary diagnostic rollback only, set both
`verification-required=false` and `allow-structural-only=true`; this bypasses
signature verification and must not be used for production SNS traffic. Disable
the adapter entirely with `bluetape4k.aws.sns.http-endpoints.enabled=false`.

`SnsOperations.findTopicArn` accepts a topic name or an explicit SNS ARN. Name
lookups use a bounded, scoped TTL/LRU cache (default: enabled, 256 entries,
5 minutes) and per-topic single-flight; setting
`bluetape4k.aws.sns.topic-arn-cache.enabled=false` disables persistent cache
storage but keeps duplicate lookup suppression. Configure `account-id` to
enforce same-account ARN validation. Without it, explicit ARN input fails
closed unless `allow-cross-account-topic-arn=true` is an intentional opt-in.
Explicit ARN resolution also requires an effective `region` so wildcard or
unknown-region ARNs cannot bypass the scope boundary.
An application-provided SNS client whose endpoint or region cannot be inspected
fails fast and requires an explicitly supplied resolver. If no region is
configured, the resolver uses the final region selected by the AWS SDK provider
chain; explicitly configured endpoint/region values must still match the client.
Directly constructed `SnsCoroutinesTemplate` instances require their client
identity to match `SnsProperties`; inject a resolver explicitly for a different
or uninspectable client.
Define a custom `SnsTopicArnResolver` or `SnsTopicArnCache` bean for a scoped
configuration override; these beans do not by themselves provide a behavior-preserving
rollback. For that rollback, provide a custom `SnsOperations` implementation or
redeploy the last-known-good artifact. Set `bluetape4k.aws.sns.enabled=false` to
disable the complete SNS auto-configuration. Terminal lookup failures emit only
hashed scope/topic dimensions and exception type; raw ARN and topic names are not
logged.

#### SNS batch publishing

`SnsCoroutinesTemplate.publishBatch` maps `SnsPublishBatchEntry` to AWS
`PublishBatchRequestEntry` and sends at most 10 entries per SDK request. Use
`maxInFlightBatches` to bound concurrent requests; an empty request returns
without an SDK call.

```kotlin
val result = sns.publishBatch(
    SnsPublishBatchRequest(
        topicArn = topicArn,
        entries = orders.map { order ->
            SnsPublishBatchEntry(
                id = order.id,
                message = order.json,
                messageGroupId = order.groupId,       // FIFO topics only
                messageDeduplicationId = order.deduplicationId,
            )
        },
    ),
    options = SnsBatchExecutionOptions(maxInFlightBatches = 4),
)
```

`result.successful` and `result.failed` preserve input order within their own
lists and carry the entry ID for reconciliation. A transport or malformed
response raises a redacted Spring exception; cancellation is propagated and
requests are never retried automatically. FIFO group/deduplication values and
an external idempotency key remain the caller's responsibility. The low-level
Java/Kotlin SDK extensions pass SDK responses and exceptions through directly,
while this Spring API provides the safe transport/protocol boundary.

If a sibling request fails after another chunk has returned a mixed result, do
not replay the whole input blindly. Reconcile by entry ID, use FIFO
deduplication or an external idempotency store, and manually resolve entries
whose terminal response is unknown. Business rollback or compensation is not
provided. Spring Cloud AWS-style public `BatchExecutionStrategy` and converter
expansion research is tracked in [#514](https://github.com/bluetape4k/bluetape4k-aws/issues/514).
Publisher cleanup/latency telemetry and heap/throughput measurement are tracked in
[#515](https://github.com/bluetape4k/bluetape4k-aws/issues/515).

#### SNS Message conversion (since 1.0.0)

`SnsBatchMessageConverter` is an opt-in, no-network adapter from Spring
`Message<*>` values to the typed `SnsPublishBatchRequest`. The no-argument
constructor accepts `String` payloads and the second constructor accepts an
explicit suspend `SnsPayloadSerializer`; conversion completes every entry
before constructing the request. The allowlisted headers are
`SnsBatchMessageHeaders.MESSAGE_ID`, `SUBJECT`, `MESSAGE_ATTRIBUTES`,
`MESSAGE_GROUP_ID`, and `MESSAGE_DEDUPLICATION_ID`. Explicit IDs must be
`UUID`; otherwise the Spring `MessageHeaders.ID` UUID is used. Results keep
input order and conversion failures are cause-free and redact payloads,
headers, ARNs, and serializer exceptions. Cancellation preserves the original
`CancellationException` instance, and a conversion failure never calls an SNS
client.

```kotlin
val converter = SnsBatchMessageConverter(SnsPayloadSerializer { payload ->
    "{\"orderId\":\"${(payload as Order).id}\"}"
})
val request = converter.convertAll(
    topicArn = topicArn,
    messages = orders.map { order ->
        MessageBuilder.withPayload(order)
            .setHeader(SnsBatchMessageHeaders.SUBJECT, "order-created")
            .build()
    },
)
```

`spring-messaging` is `compileOnly`; applications using the converter must add
`org.springframework:spring-messaging` directly at runtime. The guarded
strategy port does not expose the AWS client or lifecycle and does not retry an
uncertain partial publish. Byte-size preflight for the 262,144-byte SNS limit,
Jackson 3 serialization, and `ByteArray` payload support are follow-up scope,
not behavior supplied by this release.

![SNS publish and HTTP endpoint flow](docs/images/readme-diagrams/bluetape4k-aws-sns-flow-23.png)

SNS can publish to an SQS subscription when the queue policy allows
`sqs:SendMessage` from the topic ARN. The `aws-spring-boot-sqs-examples`
module includes the emulator-backed SQS/SNS fanout flow.
`SnsHttpMessageParser` maps SNS HTTP JSON, checks the optional
`x-amz-sns-message-type` header, and rejects non-HTTPS or non-SNS
`SigningCertURL` hosts, but it does not validate SNS signatures.
Validate the certificate chain, `Signature`, `SignatureVersion`, and expected
`TopicArn` before processing notifications or confirming subscriptions.

### Kinesis — Spring Boot Coroutines Template

Spring Boot Kinesis support centers on `KinesisOperations`: stream creation from
explicit or configured shard counts, record publishing, shard iterator lookup,
bounded `GetRecords` polling, and a cold single-shard `Flow<Record>`. It does
not provide a listener or checkpoint runtime; collect the Flow explicitly and
store checkpoints in application code when needed.

```kotlin
import io.bluetape4k.aws.spring.kinesis.KinesisOperations
import io.bluetape4k.aws.spring.kinesis.KinesisPutRecordRequest
import software.amazon.awssdk.core.SdkBytes

class StreamPublisher(
    private val kinesis: KinesisOperations,
) {
    suspend fun publish(streamName: String, payload: String): String =
        kinesis.putRecord(
            KinesisPutRecordRequest(
                streamName = streamName,
                partitionKey = "orders",
                data = SdkBytes.fromUtf8String(payload),
            )
        ).sequenceNumber()
}
```

### EventBridge — Spring Boot Coroutines Template

Spring Boot EventBridge support centers on `EventBridgeOperations`: event bus
creation/deletion, rule creation/deletion, target add/remove, rule/target
listing, and `PutEvents`. It is an explicit operations API; it does not add
Scheduler support, hidden batching, retry, cleanup, or listener runtimes.

```kotlin
import io.bluetape4k.aws.eventbridge.model.putEventsRequestEntryOf
import io.bluetape4k.aws.spring.eventbridge.EventBridgeOperations

class EventPublisher(
    private val eventBridge: EventBridgeOperations,
) {
    suspend fun publishOrderCreated(orderId: String) {
        val response = eventBridge.putEvents(
            listOf(
                putEventsRequestEntryOf(
                    source = "orders",
                    detailType = "order.created",
                    detail = """{"orderId":"$orderId"}""",
                    eventBusName = "orders",
                )
            )
        )
        require(response.failedEntryCount() == 0) { "EventBridge rejected one or more entries." }
    }
}
```

`PutEvents`, `PutTargets`, and `RemoveTargets` can partially succeed. Inspect
the raw response before committing downstream state.

### S3 Object IO — Coroutines (`aws-java` module)

S3 coroutine support extends AWS SDK v2 `S3AsyncClient` and
`S3TransferManager`. The object helpers cover bucket checks, typed get/put
overloads, paged object listing as a cold `Flow`, and explicit move semantics.
Transfer-manager helpers are available under `io.bluetape4k.aws.s3.transfer.*`
for larger upload/download paths.

![S3 coroutine support map](docs/images/readme-diagrams/bluetape4k-aws-s3-components-24.png)

```kotlin
import io.bluetape4k.aws.s3.listAllObjects
import io.bluetape4k.aws.s3.moveObjectAtomic
import io.bluetape4k.aws.s3.putAsByteArray
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import software.amazon.awssdk.services.s3.S3AsyncClient

val s3: S3AsyncClient = S3AsyncClient.create()

suspend fun uploadObject(bucket: String, key: String, bytes: ByteArray) =
    s3.putAsByteArray(bucket, key, bytes) {
        contentLength(bytes.size.toLong())
    }

suspend fun listKeys(bucket: String, prefix: String): List<String> =
    s3.listAllObjects(bucket, prefix)
        .map { it.key() }
        .toList()

suspend fun archiveObject(bucket: String, key: String) =
    s3.moveObjectAtomic(
        srcBucketName = bucket,
        srcKey = key,
        destBucketName = bucket,
        destKey = "archive/$key",
    )
```

![S3 coroutine operation flow](docs/images/readme-diagrams/bluetape4k-aws-s3-flow-25.png)

`listAllObjects` starts S3 calls only when the returned `Flow` is collected. It
continues through `nextContinuationToken` and fails fast if S3 reports a
truncated page without a token. Normal move is copy-then-delete and can be
partial; use `moveObjectAtomic` when a failed source delete should roll back the
copied destination object.

### SQS Send / Receive — Coroutines (`aws-java` module)

SQS coroutine support extends AWS SDK v2 `SqsAsyncClient` with suspend helpers
for queue discovery, single and batch send, receive, visibility changes, message
deletion, and queue deletion. The async layer validates blank queue URLs,
receive counts, and empty batch entries before the SDK call.

![SQS coroutine support map](docs/images/readme-diagrams/bluetape4k-aws-sqs-components-26.png)

```kotlin
import io.bluetape4k.aws.sqs.changeMessageVisibility
import io.bluetape4k.aws.sqs.deleteMessage
import io.bluetape4k.aws.sqs.receiveMessages
import io.bluetape4k.aws.sqs.send
import software.amazon.awssdk.services.sqs.SqsAsyncClient

suspend fun sendMessage(client: SqsAsyncClient, queueUrl: String, body: String) =
    client.send(queueUrl, body)

suspend fun receiveMessages(client: SqsAsyncClient, queueUrl: String) =
    client.receiveMessages(queueUrl, maxResults = 10).messages()

suspend fun processOnce(client: SqsAsyncClient, queueUrl: String) {
    val message = client.receiveMessages(queueUrl, maxResults = 1).messages().firstOrNull() ?: return
    client.changeMessageVisibility(queueUrl, message.receiptHandle(), visibilityTimeout = 30)
    process(message.body())
    client.deleteMessage(queueUrl, message.receiptHandle())
}

private fun process(body: String) = Unit
```

![SQS coroutine message flow](docs/images/readme-diagrams/bluetape4k-aws-sqs-flow-27.png)

`receiveMessages` accepts `maxResults` only in the SQS range `1..10`.
Batch send, visibility, and delete helpers reject empty entry collections before
the request reaches SQS. Delete messages with the `receiptHandle` only after
processing succeeds; otherwise let the visibility timeout return the message to
the queue.

### EventBridge — Core And Framework Integration

EventBridge support covers focused event bus, rule, target, list, and
`PutEvents` helpers. EventBridge Scheduler is exposed as a separate
`io.bluetape4k.aws.scheduler` / `io.bluetape4k.aws.kotlin.scheduler` surface for
schedule and schedule-group CRUD. The Java SDK v2 module provides sync, async,
and coroutine adapters; the AWS Kotlin SDK module provides native suspend
helpers. Spring Boot adds `EventBridgeOperations`, and Ktor adds
`EventBridgeKtorPlugin`. Add `software.amazon.awssdk:eventbridge` or
`aws.sdk.kotlin:eventbridge` for event bus/rule operations, and add
`software.amazon.awssdk:scheduler` or `aws.sdk.kotlin:scheduler` for Scheduler
helpers.

![EventBridge Spring Boot and Ktor class map](docs/images/readme-diagrams/bluetape4k-aws-eventbridge-class-32.png)

`PutEvents`, `PutTargets`, and `RemoveTargets` can partially succeed. The
helpers return raw SDK responses so callers can inspect failed-entry counts and
per-entry failure details. Scheduler helpers also return raw SDK responses and
validate only bluetape4k-level request ranges such as flexible time windows,
retry policy limits, and list page sizes. Global endpoints, cross-account target
orchestration, and target-specific validation beyond SDK model types stay
outside these thin helper layers.

### Step Functions — execution helpers (since 1.0.0)

The `1.0.0` release provides thin execution helpers for `StartExecution`,
`StopExecution`, `DescribeExecution`, and `ListExecutions` in both SDK modules.
Java SDK v2 polling uses `SfnAsyncClient`; the Kotlin SDK uses its native suspend
`SfnClient`. Both expose raw SDK responses through a cold
`Flow<DescribeExecutionResponse>` and leave timeout, cancellation, and client
ownership with the caller. Express executions are not treated as Standard
executions by the polling helper.

Add the service SDK directly because the helper keeps it `compileOnly`:

```kotlin
// Java SDK v2
implementation("software.amazon.awssdk:sfn")

// AWS SDK for Kotlin
implementation("aws.sdk.kotlin:sfn")
```

Use the [Java module manual](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-java/),
[Kotlin module manual](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/modules/bluetape4k-aws-kotlin/), and
[testing and operations guide](https://bluetape4k.github.io/manual/bluetape4k-aws/1.1/guides/testing-and-operations/)
for Standard/Express/Map Run boundaries, IAM/KMS, quota-aware polling, and
Floci/LocalStack evidence. An emulator result does not prove production IAM or
KMS access.

### Lambda — bounded invocation helpers (since 1.0.0)

The `1.0.0` release exposes a thin `Invoke` surface in both SDK modules: Java sync/async/coroutine
extensions and Kotlin native suspend extensions. The result keeps the raw SDK
response and copied payload, treats `FunctionError` as returned data, and
optionally decodes the Lambda tail log. Service SDKs remain `compileOnly`; add
`software.amazon.awssdk:lambda` or `aws.sdk.kotlin:lambda` at runtime.

```kotlin
// Java SDK v2
withLambdaClient(region = Region.AP_NORTHEAST_2) { client ->
    val result = client.invokeString("orders-handler", "{\"id\":1}")
    check(!result.hasFunctionError)
}

// AWS SDK for Kotlin
withLambdaClient(region = "ap-northeast-2") { client ->
    val result = client.invokeString("orders-handler", "{\"id\":1}")
    check(!result.hasFunctionError)
}
```

The caller owns function deployment, IAM, retries, polling, logging policy, and
client lifetime. Use the opt-in Lambda smoke lane only with a pre-deployed
function and explicit function/region inputs; Floci is currently classified as
unsupported for Lambda invocation and missing inputs skip before client creation.

### DynamoDB — Native Suspend (`bluetape4k-aws-kotlin` module)

The Kotlin DynamoDB module keeps the AWS Kotlin SDK surface intact and adds a
thin support layer for client lifecycle, table helpers, request builders,
`AttributeValue` conversion, scan pagination, and batch write retries.
`withDynamoDbClient` creates a scoped client and closes it after the suspend
block, while helper builders fail fast on blank table names, blank regions, and
empty item maps.

![DynamoDB native suspend support map](docs/images/readme-diagrams/bluetape4k-aws-dynamodb-components-28.png)

```kotlin
import aws.sdk.kotlin.services.dynamodb.model.AttributeValue
import io.bluetape4k.aws.kotlin.dynamodb.*
import io.bluetape4k.aws.kotlin.dynamodb.model.toAttributeValueMap
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.toList

// One-shot: auto-close after the block
suspend fun writeAndScan(tableName: String) =
    withDynamoDbClient(region = "ap-northeast-2") { client ->
        client.putItem(tableName, mapOf("id" to "u1", "name" to "Alice"))

        client.scanPaginated(tableName, exclusiveStartKey = emptyMap(), limit = 25)
            .mapNotNull { it.items }
            .toList()
    }

data class User(val id: String, val name: String)

val userMapper = DynamoItemMapper<User> { user ->
    mapOf("id" to AttributeValue.S(user.id), "name" to AttributeValue.S(user.name))
}

val userReader = DynamoItemReader<User> { item ->
    User(id = item.getValue("id").asS(), name = item.getValue("name").asS())
}

fun userAttributes(user: User) = mapOf("id" to user.id, "name" to user.name).toAttributeValueMap()
```

![DynamoDB suspend item and batch flow](docs/images/readme-diagrams/bluetape4k-aws-dynamodb-flow-29.png)

Use `DynamoDbBatchExecutor` when writes or deletes may exceed DynamoDB's
25-item `BatchWriteItem` limit. It chunks requests, applies a Resilience4j
retry, and recursively retries `unprocessedItems` until they are accepted or the
configured retry ceiling is reached.

### DynamoDB Streams — Flow and checkpoints (Java/Kotlin SDKs)

Issue #469 adds the same at-least-once consumer contract to both SDK modules.
The Java SDK v2 path uses `DynamoDbStreamsAsyncClient`; the native Kotlin path
uses `DynamoDbStreamsClient`. Both expose `recordFlow` for one shard and
`shardRecordFlow` for a bounded root-shard graph, with
`TrimHorizon`, `Latest`, `AtSequenceNumber`, and `AfterSequenceNumber` starts.

```kotlin
// AWS SDK for Kotlin
withDynamoDbStreamsClient(region = "ap-northeast-2") { client ->
    client.shardRecordFlow(
        streamArn = streamArn,
        checkpointStore = InMemoryDynamoDbStreamsCheckpointStore(),
    ).collect { envelope ->
        handle(envelope.record)
    }
}
```

The checkpoint is saved only after downstream `emit` returns and resumes
inclusively at the saved sequence number, so duplicates are possible after a
restart. Use `withDynamoDbStreamsAsyncClient` for a short-lived Java client;
application-scoped Java clients are registered for shutdown and injected
clients remain caller-owned. New emulator coverage runs against Floci first:

```bash
./gradlew :bluetape4k-aws-kotlin:test \
  --tests 'io.bluetape4k.aws.kotlin.dynamodbstreams.DynamoDbStreamsFlociTest' \
  -Dbluetape4k.aws.emulator=floci --no-daemon
```

The repository does not claim production retention, throttling, or resharding
timing from the Floci run; those remain AWS-only verification gaps.

### Kinesis — Multi-shard consumer and checkpoints (Issue #470)

The Java SDK v2 and AWS SDK for Kotlin modules now expose `consumerFlow` for a
continuously discovered multi-shard stream. The flow keeps polling sequential
within each shard, respects `maxShardConcurrency`, waits for both parent
checkpoints after a split/merge, and emits through a rendezvous boundary before
saving a checkpoint. `Sequence` checkpoints resume inclusively, so the public
delivery contract is at-least-once rather than exactly-once.

```kotlin
withKinesisClient(endpointUrl = flociEndpoint, region = "us-east-1") { client ->
    client.consumerFlow(
        streamName = "orders",
        consumerGroup = "orders-api",
        streamIdentity = "orders-generation-1",
        position = KinesisStartingPosition.TrimHorizon,
        options = KinesisConsumerOptions(ownerId = "orders-api-${instanceId}"),
        checkpointStore = durableCheckpointStore,
        leaseStore = durableLeaseStore,
    ).collect { envelope ->
        handle(envelope.record)
    }
}
```

`KinesisCheckpointStore` and `KinesisLeaseStore` are caller-owned SPIs. The
provided `InMemory*` stores are for tests and emulator runs; `Noop*` stores are
explicitly process-local and do not provide restart recovery, lease takeover,
or durable `ShardEnd`. Metrics callbacks receive only fixed labels and hashed
stream/shard/owner tokens. For local verification, use the repository's
Floci-first test lane (LocalStack is an explicit fallback):

```bash
./gradlew -Dbluetape4k.aws.emulator=floci --no-parallel --max-workers=1 \
  :bluetape4k-aws-java:test --tests '*KinesisConsumerFlociTest'
./gradlew -Dbluetape4k.aws.emulator=floci --no-parallel --max-workers=1 \
  :bluetape4k-aws-kotlin:test --tests '*KinesisConsumerFlociTest'
```

The consumer does not own the AWS client or health probes. Stop it by
cancelling the collecting scope; production rollout should stop, drain, canary,
and then scale. Rollback reuses the last durable checkpoint and never deletes
or rewinds it.

### CloudWatch Metrics — DSL (`bluetape4k-aws-kotlin` module)

CloudWatch helpers in `bluetape4k-aws-kotlin` keep the AWS Kotlin SDK response
types intact while making the common metric path shorter: create a scoped
client, build `MetricDatum` values, validate the namespace, publish one or more
metrics, and query metric metadata with optional filters.

![CloudWatch metrics DSL support map](docs/images/readme-diagrams/bluetape4k-aws-cloudwatch-components-30.png)

```kotlin
import aws.sdk.kotlin.services.cloudwatch.model.StandardUnit
import io.bluetape4k.aws.kotlin.cloudwatch.*
import io.bluetape4k.aws.kotlin.cloudwatch.model.metricDatumOf

suspend fun publishMetric(namespace: String, value: Double) =
    withCloudWatchClient(region = "ap-northeast-2") { client ->
        val datum = metricDatumOf(
            metricName = "RequestCount",
            value = value,
            unit = StandardUnit.Count,
        )

        client.putMetricData(namespace, datum)
        client.listMetrics(namespace = namespace, metricName = "RequestCount")
    }
```

![CloudWatch metrics publish and list flow](docs/images/readme-diagrams/bluetape4k-aws-cloudwatch-flow-31.png)

Use `metricDatumOf` for the usual name/value/unit case, or `metricDatum { ... }`
when you need extra fields such as `storageResolution`. `putMetricData` rejects
blank namespaces before the SDK request is sent; `listMetrics` leaves
`namespace`, `metricName`, and `dimensions` optional so callers can choose how
broadly to inspect CloudWatch metric metadata.

---

## Test Environment

Integration tests use Testcontainers-backed AWS emulators. The migration policy
is **Floci-first**: new or migrated emulator-aware tests should prefer Floci,
keep LocalStack as an explicit fallback, and treat MiniStack as an
evaluation-only candidate for coverage gaps until the same SDK smoke matrix
passes consistently.

| Scope | Current default | Supported override | Policy |
|---|---|---|---|
| `bluetape4k-aws-spring-boot` | Floci | `floci`, `localstack`, `ministack` | Floci-first; use MiniStack only for comparison runs |
| Java/Kotlin SDK wrapper tests | Floci | `floci`, `localstack` | Floci-first; LocalStack verifies Floci coverage gaps |
| Ktor and AWS example tests | Floci | `floci`, `localstack` where emulator-aware | Floci-first; LocalStack verifies Floci coverage gaps |

Override the emulator per test task with `-Dbluetape4k.aws.emulator=...` when
the module supports it. Do not change repository-wide defaults based on service
count claims alone; prove the exact AWS SDK calls used by the module.

Testcontainer launchers are shared only within a single module test JVM.
Committed tests, examples, application startup paths, and CI must not enable
Docker-level container reuse implicitly. A developer who needs local-only
container reuse for an experiment must instantiate the wrapper explicitly with
`reuse = true` outside repository defaults and keep that choice out of CI.

```bash
# Core Floci-first modules
./gradlew :bluetape4k-aws-java:test
./gradlew :bluetape4k-aws-kotlin:test
./gradlew :bluetape4k-aws-spring-boot:test
./gradlew :bluetape4k-aws-ktor:test
./gradlew :aws-ktor-dynamodb-examples:test
./gradlew :aws-ktor-exposed-examples:test
./gradlew :aws-ktor-sqs-examples:test
./gradlew :aws-ktor-service-coverage-examples:test
./gradlew :aws-spring-boot-dynamodb-examples:test
./gradlew :aws-spring-boot-exposed-examples:test
./gradlew :aws-spring-boot-s3-examples:test
./gradlew :aws-spring-boot-sqs-examples:test

# Explicit fallback for emulator coverage gaps
./gradlew :bluetape4k-aws-java:test -Dbluetape4k.aws.emulator=localstack
./gradlew :bluetape4k-aws-kotlin:test -Dbluetape4k.aws.emulator=localstack
./gradlew :bluetape4k-aws-ktor:test -Dbluetape4k.aws.emulator=localstack

# Comparison-only smoke run, where supported
./gradlew :bluetape4k-aws-spring-boot:test -Dbluetape4k.aws.emulator=ministack
```

---

## License

MIT License — see [LICENSE](LICENSE).
