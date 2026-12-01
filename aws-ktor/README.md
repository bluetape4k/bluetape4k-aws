# Module bluetape4k-aws-ktor

English | [한국어](README.ko.md)

Ktor 3 integration for bluetape4k AWS modules. It uses the AWS SDK for Kotlin and Smithy Kotlin in its public service APIs, provides AWS SigV4 signing for Ktor `HttpClient`, and offers a coroutine-friendly S3 REST client built on that signing path. Server plugins bind SES v2, SNS, SQS, DynamoDB, AWS-backed Exposed registries, S3 Access Grants, S3 Vectors, EventBridge, Kinesis, STS, IMDS, CloudWatch, and CloudWatch Logs to the Ktor application lifecycle while leaving application-owned resources with the application.

![AWS Ktor Architecture](../docs/images/readme-diagrams/aws-ktor-architecture-01.png)

## Features

- `AwsKtorCore` for optional application-level AWS defaults: region, endpoint override, Smithy credentials provider, signing clock, and AWS Kotlin client customizers.
- `AwsSigV4Plugin` for Ktor `HttpClient`.
- AWS Kotlin SDK and Smithy Kotlin credentials integration, including the default credential chain.
- Header signing and query-string signing.
- Deterministic signing options for region, service, path normalization, URL encoding, payload signing, and clock injection.
- `S3KtorClient` for S3 PutObject, GetObject, DeleteObject, ListObjectsV2, multipart upload, presigned GET/PUT URLs, content-type detection, server-side encryption headers, client-side envelope encryption, and S3-backed Ktor config object loading.
- `S3AccessGrantsKtorPlugin` for optional S3 Control-backed Access Grants data access and discovery operations.
- `S3VectorsKtorPlugin` for optional S3 Vectors discovery, vector write/read, listing, and query operations.
- `EventBridgeKtorPlugin` for event bus, rule, target, list, and `PutEvents`
  operations with raw partial-failure responses.
- `KinesisKtorPlugin` for stream creation, record publishing, shard iterator access, and explicit single-shard record `Flow` consumers.
- `StsKtorPlugin` for caller identity, assume-role, and session-token helpers.
- `SqsConsumer` Ktor `ApplicationPlugin` for coroutine SQS polling, publishing, graceful shutdown, retry visibility control, and optional manual DLQ forwarding.
- `DynamoDbKtorPlugin` for Ktor server applications that need an AWS Kotlin SDK DynamoDB client, explicit table auto-creation, and repository-style access.
- `AwsExposedPlugin` for Ktor server applications that need shared Exposed JDBC databases loaded from local properties or AWS config-source descriptors.
- `ImdsKtorPlugin` for EC2-hosted Ktor applications that need bounded metadata reads without using IMDS as the credential strategy.
- `CloudWatchKtorPlugin` and `CloudWatchLogsKtorPlugin` for explicit CloudWatch metric publishing, CloudWatch Logs setup, buffered log-event publishing, and bounded shutdown flush.
- `SesKtorPlugin` for coroutine SES v2 email operations with simple, template, and raw MIME request models.
- `SnsKtorPlugin` for coroutine SNS topic creation, topic lookup, topic publish, SMS publish, and untrusted HTTP endpoint message parsing.

## Server plugin client lifecycle

The simple client plugins for STS, SNS, SES v2, EventBridge, Kinesis, S3 Vectors, CloudWatch metrics, IMDS, and S3 Access Grants register only their plugin-created clients with the shared `ApplicationResourceRegistry`. The registry closes those clients synchronously at `ApplicationStopped`, in reverse registration order. An injected client or operations facade remains application-owned and is never registered or closed by the plugin.

Calling a runtime's `stop()` directly and closing the registry share the same idempotence guard, so either path closes a plugin-created client at most once. Late registrations follow the registry contract and are closed immediately.
`CloudWatchLogsKtorPlugin`, `SqsConsumer`, and `AwsExposedPlugin` keep their
`ApplicationStopping` flush, drain, and database-stop boundaries because those operations must complete before their clients are closed. SDK close operations are blocking bridges and do not have a new forced-shutdown timeout in these simple plugins. Cleanup is therefore guaranteed only for graceful Ktor shutdowns that reach `ApplicationStopped`.

Shutdown handlers that still need plugin-owned AWS clients must finish in `ApplicationStopping`. An `ApplicationStopped` subscriber must not assume that plugin operations remain available: the shared registry may already have closed their clients. Use explicitly caller-owned clients when another lifecycle must own finalization.

## Dependency

`aws-ktor` is an API aggregator. Its published POM exposes `bluetape4k-aws-kotlin`, the AWS SDK for Kotlin service modules and Smithy types used by its public plugin APIs, and Ktor client core. It does not expose AWS SDK v2 types. The separate wrapper modules keep service SDKs `compileOnly`; `aws-ktor` declares the Kotlin service modules needed by its public APIs as `api` dependencies.

| Dependency group                          | `aws-ktor` POM contract                                                                                                                         | Application action                                                                                     |
|-------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------|
| Bluetape wrappers and shared Ktor helpers | `bluetape4k-aws-kotlin`, `bluetape4k-io`, `bluetape4k-coroutines`, and `bluetape4k-ktor-core` are `compile` dependencies                                                                  | Add `bluetape4k-aws-ktor`; do not repeat these modules unless an explicit version override is required                       |
| AWS Kotlin SDK and Smithy public types    | CloudWatch, CloudWatch Logs, EventBridge, Kinesis, DynamoDB, S3 Control/Vectors, SES v2, SNS, SQS, STS, and Smithy credential/signing/HTTP types are `compile` dependencies             | Use the corresponding plugin types directly; these API dependencies arrive through `aws-ktor`                                |
| Runtime choices and optional integrations | The default Smithy signer and OkHttp engine are runtime dependencies. The OkHttp `5.5.0` compile-only reference used by the IMDS transport is absent from the published POM. Ktor engines/serialization, Micrometer, Exposed adapters, JDBC drivers, and the Spring Boot BOM remain optional | Add only the engine, serialization, observability, database adapter, or driver that the application installs or uses directly |

The published scope is the source of truth: `api(...)` entries are present as
`compile` dependencies in the generated POM, while `compileOnly(...)` entries are absent. Keep the central `bluetape4k-dependencies` catalog as the version owner for any dependency that the application adds directly.

```kotlin
dependencies {
    implementation("io.github.bluetape4k.aws:bluetape4k-aws-ktor:${bluetape4kAwsVersion}")

    // Runtime engine is application-owned.
    implementation("io.ktor:ktor-client-cio")

    // Add the server/runtime integration used by the application.
    implementation("io.ktor:ktor-server-core")

    // Optional integrations are application-owned.
    implementation("io.github.bluetape4k:bluetape4k-jackson3:${bluetape4kVersion}")
    implementation("io.micrometer:micrometer-core")
    implementation("io.github.bluetape4k.aws:bluetape4k-aws-exposed:${bluetape4kAwsVersion}")
    runtimeOnly("com.h2database:h2") // or the production JDBC driver
}
```

For example, `SqsConsumer` exposes `aws.sdk.kotlin.services.sqs.SqsClient` and the AWS Kotlin SQS `Message` model; `DynamoDbKtorPlugin` exposes the AWS Kotlin DynamoDB client and models. These service artifacts are public POM dependencies. Add other AWS service artifacts only when application code calls services outside the plugins, and add the optional Ktor or database integrations used by the application.

## Usage

### Shared AWS Defaults

Install `AwsKtorCore` once when multiple Ktor integrations should inherit the same AWS region, local endpoint, credentials, signing clock, or client customizers. Service-specific configuration still wins over shared defaults. Call `ktorCore()` inside `AwsKtorCore` when the application also wants the shared `bluetape4k-ktor-core` baseline: JSON content negotiation, standard status pages, and health/readiness routes.

```kotlin
import io.bluetape4k.aws.ktor.AwsKtorCore
import io.bluetape4k.aws.ktor.sqs.SqsConsumer
import io.ktor.http.Url
import io.ktor.server.application.Application
import io.ktor.server.application.install
import aws.sdk.kotlin.runtime.auth.credentials.DefaultChainCredentialsProvider

fun Application.module() {
    install(AwsKtorCore) {
        region = "ap-northeast-2"
        endpointOverride = Url("http://localhost:4566")
        kotlinCredentialsProvider = DefaultChainCredentialsProvider()
        ktorCore()
    }

    install(SqsConsumer) {
        queueName = "orders"
        onMessage<String> { body -> processOrder(body) }
    }
}
```

`S3KtorClient`, `SqsConsumer`, `SesKtorPlugin`, `SnsKtorPlugin`,
`EventBridgeKtorPlugin`, `KinesisKtorPlugin`, `StsKtorPlugin`,
`CloudWatchKtorPlugin`, `CloudWatchLogsKtorPlugin`, and `DynamoDbKtorPlugin`
can inherit shared defaults. Set a service-local `region`, `endpointOverride` /
`endpointUrl`, or credentials provider when one integration needs a different target. Use local endpoints such as `http://localhost:4566` with dummy test credentials for Floci or LocalStack; production deployments should use an AWS Kotlin credentials provider such as `DefaultChainCredentialsProvider` or an application-owned provider. For EKS/IRSA or other web-identity deployments, supply the appropriate AWS Kotlin credentials provider in `AwsKtorCore`; keep `aws.sdk.kotlin:sts` on the application runtime classpath when that provider requires STS.

Plugin-managed clients reject a custom `endpointProvider` while the client is configured; DynamoDB also rejects `endpointDiscoverer`. This lets endpoint policy fail before credentials are resolved. Set a fixed target with `endpointOverride` or `endpointUrl`; HTTPS is required unless `allowInsecureLocalHttpEndpoint` explicitly permits a literal loopback HTTP endpoint. Caller-injected clients bypass plugin endpoint checks, so their owner must enforce the same policy.

```kotlin
import io.bluetape4k.aws.ktor.client.AwsSigV4Plugin
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import aws.sdk.kotlin.runtime.auth.credentials.DefaultChainCredentialsProvider

val client = HttpClient(CIO) {
    install(AwsSigV4Plugin) {
        region = "ap-northeast-2"
        service = "execute-api"
        credentialsProvider = DefaultChainCredentialsProvider()
    }
}

val response = client.get("https://example.execute-api.ap-northeast-2.amazonaws.com/prod/orders")
```

Close application-owned `HttpClient` instances when the application scope ends.

## EC2 IMDS Plugin

Use `ImdsKtorPlugin` only for EC2-hosted applications that need instance metadata. Installing the plugin creates or stores an operations facade but does not call the metadata endpoint. Each operation is bounded by `requestTimeout`.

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
        "instanceType" to imds().instanceType(),
        "region" to imds().region(),
        "availabilityZone" to imds().availabilityZone(),
    )
```

For tests or custom metadata routing, set `endpoint` explicitly. Otherwise the plugin uses the configured `endpointMode`. `AwsKtorCore.endpointOverride` is not inherited automatically because IMDS is not a normal AWS service endpoint. Credential lookup should use `DefaultChainCredentialsProvider`, STS web identity, or another explicit AWS Kotlin credentials provider. `ImdsKtorOperations` exposes IAM role names only and does not expose temporary credential documents. Its owned HTTP transport accepts the configured EC2 link-local endpoint (or an explicit loopback endpoint for tests), rejects remote HTTP overrides, disables redirects and connection retries, and bypasses system proxies.

## Payload Signing

The plugin signs no-body requests and replayable `OutgoingContent.ByteArrayContent`
payloads directly. Streaming content is rejected while `payloadSigningEnabled`
is `true`, because a client plugin cannot safely consume and replay arbitrary Ktor streams before the engine sends them.

Set `payloadSigningEnabled = false` only when the target AWS service accepts an unsigned payload for the request shape.

```kotlin
install(AwsSigV4Plugin) {
    region = "ap-northeast-2"
    service = "execute-api"
    payloadSigningEnabled = false
}
```

## S3 Client

`S3KtorClient` uses the AWS Kotlin SDK credential provider and Smithy SigV4 signer with S3-specific signing flags:
`doubleUrlEncode=false`, `normalizePath=false`, and unsigned payloads. The factory uses `DefaultChainCredentialsProvider` when no provider is supplied. It supports path-style endpoints for local emulators and virtual-hosted AWS S3 endpoints when the bucket name is DNS-safe. If `endpointOverride` is set, the client uses path-style URLs. HTTPS is required except for literal loopback HTTP endpoints when `allowInsecureLocalHttpEndpoint = true` is explicitly set.

```kotlin
import io.bluetape4k.aws.ktor.s3.s3KtorClientOf
import io.bluetape4k.aws.ktor.s3.S3KtorAddressingStyle
import io.ktor.http.Url

val s3 = s3KtorClientOf(
    region = "ap-northeast-2",
    endpointOverride = Url("http://localhost:4566"), // optional, for LocalStack
    addressingStyle = S3KtorAddressingStyle.Path,
    allowInsecureLocalHttpEndpoint = true,
)

suspend fun roundTrip(bucket: String, key: String): String {
    s3.putObject(
        bucket = bucket,
        key = key,
        bytes = "hello".encodeToByteArray(),
        contentType = "text/plain; charset=utf-8",
    )
    return s3.getObjectBytes(bucket, key).decodeToString()
}

suspend fun createDownloadUrl() =
    s3.presignGetObject(bucket = "demo-bucket", key = "hello.txt", expires = java.time.Duration.ofMinutes(15))
```

`s3KtorClientOf` owns the internally created `HttpClient` and any default credential provider it creates; call `close()` or use Kotlin `use { ... }` when the client is short-lived. A caller-supplied provider remains caller-owned. Presigned URL generation is suspending, and expiry must be between 1 second and 7 days.

To inherit application defaults outside a server plugin, pass the installed defaults explicitly:

```kotlin
import io.bluetape4k.aws.ktor.awsKtorDefaults
import io.bluetape4k.aws.ktor.s3.s3KtorClientOf
import io.ktor.server.application.Application

fun Application.s3Client() = s3KtorClientOf(defaults = awsKtorDefaults())
```

Runnable S3 examples live in
[`examples/aws-ktor-s3-examples`](../examples/aws-ktor-s3-examples) and include basic object routes plus content-type detection, config object, presigned URL, and client-side encryption scenarios.

### Advanced S3 Helpers

`S3KtorClient` includes opt-in helpers for advanced object workflows. They add S3 request structure without forcing extra AWS service clients into the runtime:

- `putObjectDetectingContentType(...)` detects a content type from the object key and payload, then falls back to `application/octet-stream`.
- `putEncryptedObject(...)` and `createEncryptedMultipartUpload(...)` render S3 server-side encryption headers for SSE-S3, SSE-KMS, DSSE-KMS, bucket keys, and SSE-C.
- `S3KtorClientSideEncryption` performs local AES-GCM envelope encryption before upload and stores the encrypted data key and nonce in S3 metadata.
- `putConfigObject(...)` and `getConfigObject(...)` store and load text config files from S3 without coupling them to Spring `Environment` or a specific Ktor `ApplicationConfig` parser.

![Advanced S3 helper architecture](../docs/images/readme-diagrams/aws-ktor-s3-advanced-architecture-01.png)

#### Scenario: Secure Config Bootstrap

A Ktor service can bootstrap runtime configuration from S3, then write sensitive objects with server-side or client-side encryption:

1. Store `application.conf` or tenant overrides with `putConfigObject(...)`.
2. Load the text at startup with `getConfigObject(...)` and parse it in the application-owned config layer.
3. Upload user or tenant payloads with `putObjectDetectingContentType(...)`.
4. Add SSE-S3/SSE-KMS headers with `putEncryptedObject(...)` when S3 should own encryption at rest.
5. Use `S3KtorClientSideEncryption` when payloads must be encrypted before they leave the process.

![Advanced S3 upload/load sequence](../docs/images/readme-diagrams/aws-ktor-s3-advanced-sequence-01.png)

```kotlin
import io.bluetape4k.aws.ktor.s3.S3KtorServerSideEncryption

suspend fun uploadSecureConfig(s3: S3KtorClient) {
    s3.putConfigObject(
        bucket = "demo-bucket",
        key = "config/application.conf",
        text = "ktor { deployment { port = 8080 } }",
        metadata = mapOf("source" to "s3"),
    )

    s3.putEncryptedObject(
        bucket = "demo-bucket",
        key = "secure/report.txt",
        bytes = "secret".encodeToByteArray(),
        encryption = S3KtorServerSideEncryption.Kms(
            keyId = "alias/app",
            encryptionContext = mapOf("tenant" to "demo"),
            bucketKeyEnabled = true,
        ),
    )
}
```

Client-side encryption intentionally depends on an injected
`S3KtorDataKeyProvider` instead of directly depending on KMS. A production provider can wrap AWS KMS `GenerateDataKey` and `Decrypt`; tests or local tools can use an in-memory provider. Keep plaintext data keys process-local and do not persist them outside the provider boundary.

### S3 Access Grants

`S3AccessGrantsKtorPlugin` installs a suspend operations facade backed by the AWS Kotlin SDK `S3ControlClient`. It keeps Access Grants in the S3 Control boundary: object REST calls stay in `S3KtorClient`, while data-access and discovery calls use `application.s3AccessGrants()`.

![Ktor S3 Access Grants flow](../docs/images/readme-diagrams/aws-ktor-s3-access-grants-flow-01.png)

The plugin can use caller-owned `S3AccessGrantsKtorOperations`, a caller-owned
`S3ControlClient`, or a plugin-managed client created from `AwsKtorCore`
defaults plus service-specific customizers. The facade returns native Kotlin SDK
models for `getDataAccess`, `listCallerAccessGrants`, `listAccessGrants`,
`listAccessGrantsInstances`, `listAccessGrantsLocations`,
`createAccessGrant`, `getAccessGrant`, `deleteAccessGrant`,
`createAccessGrantsInstance`, `getAccessGrantsInstance`,
`deleteAccessGrantsInstance`, `createAccessGrantsLocation`,
`getAccessGrantsLocation`, `updateAccessGrantsLocation`, and
`deleteAccessGrantsLocation`. Each template call is one native suspend client
call: retry, timeout, request rewriting, and exception wrapping remain caller or
SDK-client policy. New management methods are JVM-default methods for source and
binary compatibility; a legacy caller-owned implementation receives a
payload-free `UnsupportedOperationException` until it opts in.

Identity Center association (`associateAccessGrantsIdentityCenter`,
`dissociateAccessGrantsIdentityCenter`), prefix lookup
(`getAccessGrantsInstanceForPrefix`), resource-policy operations
(`getAccessGrantsInstanceResourcePolicy`, `putAccessGrantsInstanceResourcePolicy`,
`deleteAccessGrantsInstanceResourcePolicy`), and paginator/Flow facades remain
available on the native `S3ControlClient` and are intentionally deferred from
this facade. A caller-owned client or operations facade is never closed by the
plugin; only a plugin-created client is registered with the application resource
lifecycle.

```kotlin
import io.bluetape4k.aws.ktor.AwsKtorCore
import io.bluetape4k.aws.ktor.s3.accessgrants.S3AccessGrantsKtorPlugin
import io.bluetape4k.aws.ktor.s3.accessgrants.s3AccessGrants
import io.ktor.server.application.Application
import io.ktor.server.application.install
import aws.sdk.kotlin.runtime.auth.credentials.DefaultChainCredentialsProvider
import aws.sdk.kotlin.services.s3control.model.GetDataAccessRequest

fun Application.module() {
    install(AwsKtorCore) {
        region = "ap-northeast-2"
        kotlinCredentialsProvider = DefaultChainCredentialsProvider()
        ktorCore()
    }

    install(S3AccessGrantsKtorPlugin)
}

suspend fun Application.readGrantedCredentials(accountId: String, target: String) =
    s3AccessGrants().getDataAccess(
        GetDataAccessRequest {
            this.accountId = accountId
            this.target = target
        },
    )
```

### S3 Vectors

`S3VectorsKtorPlugin` installs a Ktor operations facade backed by the AWS Kotlin SDK `S3VectorsClient`. It keeps S3 Vectors out of the default S3 object API because AWS exposes vectors through the separate
`s3vectors` service.

```kotlin
import io.bluetape4k.aws.ktor.AwsKtorCore
import io.bluetape4k.aws.ktor.s3vectors.S3VectorsKtorPlugin
import io.bluetape4k.aws.ktor.s3vectors.s3Vectors
import io.ktor.server.application.Application
import io.ktor.server.application.install
import aws.sdk.kotlin.runtime.auth.credentials.DefaultChainCredentialsProvider
import aws.sdk.kotlin.services.s3vectors.model.ListIndexesRequest

fun Application.module() {
    install(AwsKtorCore) {
        region = "ap-northeast-2"
        kotlinCredentialsProvider = DefaultChainCredentialsProvider()
        ktorCore()
    }

    install(S3VectorsKtorPlugin)
}

suspend fun Application.listSemanticIndexes(vectorBucketName: String) =
    s3Vectors().listIndexes(
        ListIndexesRequest { this.vectorBucketName = vectorBucketName },
    )
```

The plugin can use a caller-owned `S3VectorsKtorOperations`, a caller-owned
`S3VectorsClient`, or a plugin-owned client built from `AwsKtorCore`
defaults plus S3 Vectors customizers. It does not claim emulator-backed S3 Vectors behavior.

## EventBridge Server Plugin

`EventBridgeKtorPlugin` installs a suspend operations facade backed by the AWS Kotlin SDK `EventBridgeClient`. It can use an application-owned `EventBridgeKtorOperations`, an application-owned client, or a plugin-owned client created from `AwsKtorCore` defaults plus EventBridge customizers. Injected clients are not closed by the plugin.

![EventBridge Spring Boot and Ktor class map](../docs/images/readme-diagrams/bluetape4k-aws-eventbridge-class-32.png)

```kotlin
import aws.sdk.kotlin.services.eventbridge.model.PutEventsRequestEntry
import io.bluetape4k.aws.ktor.AwsKtorCore
import io.bluetape4k.aws.ktor.eventbridge.EventBridgeKtorPlugin
import io.bluetape4k.aws.ktor.eventbridge.eventBridge
import io.ktor.server.application.Application
import io.ktor.server.application.install
import aws.sdk.kotlin.runtime.auth.credentials.DefaultChainCredentialsProvider

fun Application.module() {
    install(AwsKtorCore) {
        region = "ap-northeast-2"
        kotlinCredentialsProvider = DefaultChainCredentialsProvider()
        ktorCore()
    }

    install(EventBridgeKtorPlugin) {
        defaultEventBusName = "orders"
    }
}

suspend fun Application.publishOrderCreated(orderId: String) {
    val response = eventBridge().putEvents(
        listOf(
            PutEventsRequestEntry {
                source = "orders"
                detailType = "order.created"
                detail = """{"orderId":"$orderId"}"""
            }
        )
    )
    require(response.failedEntryCount == 0) { "EventBridge rejected one or more entries." }
}
```

`defaultEventBusName` applies only to rule, target, and list operations that omit an event bus name. `PutEvents` entries are not rewritten. `PutEvents`,
`PutTargets`, and `RemoveTargets` can partially succeed, so callers must inspect the returned SDK response.

## Kinesis And STS Server Plugins

`KinesisKtorPlugin` installs suspend Kinesis operations backed by the AWS Kotlin SDK `KinesisClient`. The consumer API is intentionally explicit: each
`recordFlow` call reads one shard, is cold until collected, and does not manage leases or checkpoints.

```kotlin
import io.bluetape4k.aws.ktor.kinesis.KinesisKtorPlugin
import io.bluetape4k.aws.ktor.kinesis.KinesisKtorStream
import io.bluetape4k.aws.ktor.kinesis.KinesisPutRecordRequest
import io.bluetape4k.aws.ktor.kinesis.KinesisRecordFlowRequest
import io.bluetape4k.aws.ktor.kinesis.kinesis
import io.ktor.server.application.Application
import io.ktor.server.application.install
import kotlinx.coroutines.flow.collect


fun Application.module() {
    install(KinesisKtorPlugin) {
        streams = mapOf("orders" to KinesisKtorStream(shardCount = 1))
    }
}

suspend fun Application.publishOrder(json: String) {
    kinesis().putRecord(
        KinesisPutRecordRequest(
            streamName = "orders",
            partitionKey = "order-1",
            data = json.encodeToByteArray(),
        )
    )
}

suspend fun Application.collectShard() {
    kinesis().recordFlow(
        KinesisRecordFlowRequest(
            streamName = "orders",
            shardId = "shardId-000000000000",
        )
    ).collect { record -> process(record) }
}
```

`StsKtorPlugin` installs STS identity/session helpers. It returns raw AWS SDK responses so route code can inspect account, ARN, credentials, expiration, and session metadata.

```kotlin
import io.bluetape4k.aws.ktor.sts.StsAssumeRoleRequest
import io.bluetape4k.aws.ktor.sts.StsKtorPlugin
import io.bluetape4k.aws.ktor.sts.sts
import io.ktor.server.application.Application
import io.ktor.server.application.install

fun Application.module() {
    install(StsKtorPlugin)
}

suspend fun Application.currentCallerArn(): String =
    sts().callerIdentity().arn.orEmpty()

suspend fun Application.assumeOrdersRole(): String =
    sts().assumeRole(
        StsAssumeRoleRequest(
            roleArn = "arn:aws:iam::123456789012:role/orders",
            sessionName = "orders-api",
        )
    ).credentials?.accessKeyId.orEmpty()
```

## CloudWatch Metrics And Logs

`CloudWatchKtorPlugin` installs coroutine CloudWatch metric operations into a Ktor application. Installing the plugin only stores the operations facade; it does not publish metrics until application code invokes `application.cloudWatch()`.

```kotlin
import io.bluetape4k.aws.ktor.cloudwatch.CloudWatchKtorPlugin
import io.bluetape4k.aws.ktor.cloudwatch.cloudWatch
import io.ktor.server.application.Application
import io.ktor.server.application.install
import aws.sdk.kotlin.services.cloudwatch.model.MetricDatum
import aws.sdk.kotlin.services.cloudwatch.model.StandardUnit

fun Application.module() {
    install(CloudWatchKtorPlugin) {
        namespace = "Orders/Ktor"
        batchSize = 1000
    }
}

suspend fun Application.publishLatency(millis: Double) {
    cloudWatch().putMetricDatum(
        MetricDatum {
            metricName = "order.latency"
            unit = StandardUnit.Milliseconds
            value = millis
        }
    )
}
```

`CloudWatchLogsKtorPlugin` installs CloudWatch Logs operations and a small buffered runtime. It does not replace application logging appenders. Append events explicitly through the runtime, or call `cloudWatchLogs()` operations directly. Buffered events are flushed on `ApplicationStopping` within
`shutdownFlushTimeout`.

```kotlin
import io.bluetape4k.aws.ktor.cloudwatch.CloudWatchLogsKtorPlugin
import io.bluetape4k.aws.ktor.cloudwatch.CloudWatchLogsKtorRuntimeKey
import io.ktor.server.application.Application
import io.ktor.server.application.install
import java.time.Duration

fun Application.module() {
    install(CloudWatchLogsKtorPlugin) {
        logGroupName = "/app/orders"
        logStreamName = "ktor"
        batchSize = 10000
        flushInterval = Duration.ofSeconds(5)
        shutdownFlushTimeout = Duration.ofSeconds(5)
    }
}

suspend fun Application.publishAudit(message: String) {
    attributes[CloudWatchLogsKtorRuntimeKey].append(message)
}
```

Shutdown flush is bounded by `shutdownFlushTimeout`. The default
`CloudWatchLogsShutdownPolicy.WarnAndContinue` records the timeout as a warning and a `CloudWatchLogsShutdownObservation`, then continues shutdown. Register an observer to send pending/dropped event counts to an application metric or tracing backend.

```kotlin
install(CloudWatchLogsKtorPlugin) {
    shutdownPolicy = CloudWatchLogsShutdownPolicy.WarnAndContinue
    shutdownObserver { observation ->
        recordShutdownObservation(observation)
    }
}
```

`CloudWatchLogsShutdownObservation.pendingEventCount` is the number of events left in the buffer immediately before client close, while
`droppedEventCount` records events this runtime will not retry during that shutdown. Caller cancellation rethrows the original `CancellationException`
after cleanup. Set `shutdownPolicy = CloudWatchLogsShutdownPolicy.ThrowOnTimeout`
when a timeout must fail shutdown; the plugin-owned client is closed and the observer is notified before `CloudWatchLogsShutdownTimeoutException` is thrown.

Use `CloudWatchKtorMeterPublishingTemplate` when a service wants to publish the current Micrometer measurements to CloudWatch. This helper reads an existing
`MeterRegistry` only when invoked and does not register a scheduled CloudWatch registry exporter.

## SES And SNS Server Plugins

`SesKtorPlugin` installs a coroutine SES v2 operations facade for application routes that send email. The plugin can use an injected application-owned
`SesV2Client`, an injected operations facade, or a plugin-owned client created from `AwsKtorCore` and service-local settings. Injected clients are not closed by the plugin; plugin-owned clients are closed on `ApplicationStopped`.

```kotlin
import io.bluetape4k.aws.ktor.ses.SesEmailAddressSet
import io.bluetape4k.aws.ktor.ses.SesEmailBody
import io.bluetape4k.aws.ktor.ses.SesEmailRequest
import io.bluetape4k.aws.ktor.ses.SesKtorPlugin
import io.bluetape4k.aws.ktor.ses.ses
import io.ktor.server.application.Application
import io.ktor.server.application.install

fun Application.module() {
    install(SesKtorPlugin) {
        region = "ap-northeast-2"
        defaultFrom = "noreply@example.com"
        configurationSetName = "orders"
    }
}

suspend fun Application.sendOrderEmail(to: String, orderId: String): String =
    ses().sendEmail(
        SesEmailRequest(
            destination = SesEmailAddressSet(to = listOf(to)),
            subject = "Order $orderId",
            body = SesEmailBody(text = "Your order was accepted."),
        )
    ).messageId.orEmpty()
```

`SnsKtorPlugin` installs SNS topic/SMS operations and an SNS HTTP endpoint message parser. Parsed HTTP endpoint messages are intentionally untrusted:
validate the SNS signature, certificate chain, expected topic ARN, and replay policy before calling `TrustedSnsHttpMessage.fromVerified(...)`.

```kotlin
import io.bluetape4k.aws.ktor.sns.SnsKtorPlugin
import io.bluetape4k.aws.ktor.sns.SnsKtorTopic
import io.bluetape4k.aws.ktor.sns.SnsHttpMessage
import io.bluetape4k.aws.ktor.sns.TrustedSnsHttpMessage
import io.bluetape4k.aws.ktor.sns.sns
import io.bluetape4k.aws.ktor.sns.snsHttpMessageParser
import io.ktor.server.application.Application
import io.ktor.server.application.install

fun Application.module() {
    install(SnsKtorPlugin) {
        region = "ap-northeast-2"
        topics = mapOf("orders" to SnsKtorTopic())
    }
}

suspend fun Application.publishOrderEvent(json: String): String {
    val topicArn = sns().findTopicArn("orders")
        ?: sns().createConfiguredTopic("orders")
    return sns().publish(topicArn = topicArn, message = json).messageId.orEmpty()
}

fun Application.parseSnsMessage(json: String, header: String?): SnsHttpMessage =
    snsHttpMessageParser().parse(json, messageTypeHeader = header)

fun trustSnsMessageAfterVerification(message: SnsHttpMessage): TrustedSnsHttpMessage =
    TrustedSnsHttpMessage.fromVerified(
        message
    )
```

SES request models defensively copy raw MIME bytes and validate message size before SDK submission. SNS HTTP parsing applies the shared 256 KiB decoded-envelope policy before mapping to the Ktor model. It rejects malformed or duplicate JSON, missing or non-string required fields, mismatched `x-amz-sns-message-type` headers, and signing certificate URLs outside the exact SNS partition and region allowlist. Structural failures expose a low-cardinality `SnsHttpEnvelopeRejectionReason` and redacted messages. Parsing does not authenticate a message; signature verification, credentials, IAM policy, retries, and replay protection remain caller-owned.

## SQS Consumer And Publisher

`SqsConsumer` installs one SQS consumer runtime into a Ktor application. The runtime starts pollers on `ApplicationStarted`, drains in-flight handlers on
`ApplicationStopping`, and is also available through `application.sqsConsumer()`
for publishing.

![SQS Consumer And Publisher diagram](../docs/images/readme-diagrams/aws-ktor-sequence-01.png)

```kotlin
import io.bluetape4k.aws.ktor.sqs.SqsConsumer
import io.bluetape4k.aws.ktor.sqs.sqsConsumer
import io.ktor.server.application.Application
import io.ktor.server.application.install
import aws.sdk.kotlin.runtime.auth.credentials.DefaultChainCredentialsProvider
import aws.sdk.kotlin.services.sqs.SqsClient

fun Application.module() {
    val sqs = SqsClient {
        region = "ap-northeast-2"
        credentialsProvider = DefaultChainCredentialsProvider()
    }

    install(SqsConsumer) {
        sqsClient = sqs
        queueName = "orders"
        coroutines = 4
        maxMessages = 10
        waitTimeSeconds = 20
        visibilityTimeoutSeconds = 30
        shutdownTimeout = java.time.Duration.ofSeconds(30)

        onMessage<String> { body ->
            processOrder(body)
        }
    }
}

suspend fun Application.publishOrder(json: String) {
    sqsConsumer().send(json)
}
```

For explicit acknowledgement flows, opt out of automatic delete and use
`ack()` / `nack()` inside the handler. Interceptors run around receive, invoke, ack, and nack hooks. Observers emit lightweight events that can be bridged to Micrometer, OpenTelemetry, or logs without adding a metrics dependency to this module.

```kotlin
import io.bluetape4k.aws.ktor.sqs.SqsConversionFailurePolicy
import io.bluetape4k.aws.ktor.sqs.SqsFixedFailureVisibilityStrategy
import io.bluetape4k.aws.ktor.sqs.micrometer

install(SqsConsumer) {
    sqsClient = sqs
    queueName = "orders"
    deleteOnSuccess = false
    conversionFailurePolicy = SqsConversionFailurePolicy.HandleAsFailure
    failureVisibilityStrategy = SqsFixedFailureVisibilityStrategy(timeoutSeconds = 5)
    micrometer(meterRegistry)

    onMessage<String> { body ->
        if (shouldRetryLater(body)) {
            nack(timeoutSeconds = 30)
            return@onMessage
        }

        processOrder(body)
        ack()
    }
}
```

The Micrometer observer records `bluetape4k.aws.ktor.sqs.operation` timers for send, receive, invoke, ack, nack, conversion failure, and retry/failure events. Default tags avoid queue URLs, message IDs, and receipt handles.

The application owns the injected `SqsClient`; the plugin never closes it. Close the client when the application scope ends. When no client is injected,
`SqsConsumer` can create a plugin-owned client from `AwsKtorCore` or service-local settings and closes that client on `ApplicationStopping`. The consumer runtime is one-shot: repeated `start()`/`stop()` calls are idempotent, `stop()` before `start()` permanently stops the runtime, and a
`start()` after `STOPPED` fails fast with `IllegalStateException`.

Runnable SQS examples live in
[`examples/aws-ktor-sqs-examples`](../examples/aws-ktor-sqs-examples) and cover Floci-backed publishing, manual ack/nack, retry-once redelivery, interceptors, and observer summaries.

### Micrometer S3 Wrapper

Use `withMicrometer(...)` when a Ktor service wants operation timers around selected `S3KtorClient` calls without making Micrometer mandatory for every
`aws-ktor` user.

```kotlin
import io.bluetape4k.aws.ktor.s3.S3KtorClient
import io.bluetape4k.aws.ktor.s3.withMicrometer
import io.micrometer.core.instrument.MeterRegistry

suspend fun loadDocument(s3: S3KtorClient, meterRegistry: MeterRegistry): ByteArray {
    val observedS3 = s3.withMicrometer(meterRegistry)
    return observedS3.getObjectBytes("documents", "orders/latest.json")
}
```

The wrapper records `bluetape4k.aws.ktor.s3.operation` timers for selected put/get/delete/list/presign operations. Bucket tags are disabled by default and object keys are never default tags.

## DynamoDB Server Plugin

`DynamoDbKtorPlugin` installs an AWS Kotlin SDK `DynamoDbClient` into the Ktor application lifecycle and exposes it through `application.dynamoDb()`. The plugin can use an injected application-owned client or create one from
`region`, `endpointUrl`, and credentials. Injected clients are not closed by the plugin; plugin-created clients are registered with the shared
`ApplicationResourceRegistry` and closed synchronously on `ApplicationStopped`. The AWS adapter keeps its `closeTimeout` bridge; the shared registry does not take ownership of credentials, retry, or timeout policy. This is a graceful shutdown hook and does not guarantee cleanup after a forced process exit. When `AwsKtorCore` is installed, omitted `region`, `endpointUrl`, credentials, HTTP engine, and DynamoDB customizers inherit from shared defaults.

Table creation is explicit. Set `autoCreateTables = true` and register table definitions with `table { }` when local development or tests should create missing tables. Existing tables are skipped; schema verification is left to operations and migration tooling. Auto-creation runs during `ApplicationStarted`
and blocks Ktor startup until each registered table is ready or
`tableReadyTimeout` expires.

```kotlin
import aws.sdk.kotlin.services.dynamodb.model.AttributeValue
import aws.sdk.kotlin.services.dynamodb.model.BillingMode
import io.bluetape4k.aws.kotlin.dynamodb.DynamoItemMapper
import io.bluetape4k.aws.kotlin.dynamodb.DynamoItemReader
import io.bluetape4k.aws.kotlin.dynamodb.model.partitionKeyOf
import io.bluetape4k.aws.kotlin.dynamodb.model.stringAttrDefinitionOf
import io.bluetape4k.aws.ktor.dynamodb.DynamoDbKtorPlugin
import io.bluetape4k.aws.ktor.dynamodb.dynamoDb
import io.ktor.server.application.Application
import io.ktor.server.application.install

data class Order(val id: String, val status: String)

val orderMapper = DynamoItemMapper<Order> { order ->
    mapOf(
        "id" to AttributeValue.S(order.id),
        "status" to AttributeValue.S(order.status),
    )
}
val orderReader = DynamoItemReader<Order> { item ->
    Order(
        id = item.getValue("id").asS(),
        status = item.getValue("status").asS(),
    )
}
val orderKeyMapper = DynamoItemMapper<String> { id ->
    mapOf("id" to AttributeValue.S(id))
}

fun Application.module() {
    install(DynamoDbKtorPlugin) {
        region = "ap-northeast-2"
        autoCreateTables = true
        table(
            tableName = "orders",
            keySchema = listOf(partitionKeyOf("id")),
            attributeDefinitions = listOf(stringAttrDefinitionOf("id")),
        ) {
            billingMode = BillingMode.PayPerRequest
        }
    }
}

suspend fun Application.findOrder(id: String): Order? =
    dynamoDb()
        .repository("orders", orderMapper, orderReader, orderKeyMapper)
        .findById(id)
```

The repository intentionally uses explicit `DynamoItemMapper` and
`DynamoItemReader` functions. It does not depend on the AWS Kotlin DynamoDB Mapper because that mapper is still a Developer Preview API.

## AWS Exposed Server Plugin

`AwsExposedPlugin` installs one `AwsExposedKtorRuntime` into the Ktor application lifecycle. Startup creates a shared `AwsExposedDatabaseRegistry`
from `bluetape4k-aws-exposed`; shutdown closes it once. Route code can use the runtime, a default or named handle, an Exposed `Database`, or a suspend transaction helper.

```kotlin
import io.bluetape4k.aws.ktor.exposed.AwsExposedPlugin
import io.bluetape4k.aws.ktor.exposed.awsExposedTransaction
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import org.jetbrains.exposed.v1.jdbc.selectAll

fun Application.module() {
    install(AwsExposedPlugin) {
        defaultDatabase {
            url = "jdbc:postgresql://localhost:5432/orders"
            driverClassName = "org.postgresql.Driver"
            username = "orders"
            password = "change-me"
            pool {
                maximumPoolSize = 8
                minimumIdle = 1
            }
        }
        database("analytics") {
            url = "jdbc:postgresql://localhost:5432/analytics"
            driverClassName = "org.postgresql.Driver"
            username = "analytics"
        }
    }

    routing {
        get("/orders/count") {
            val count = call.awsExposedTransaction {
                Orders.selectAll().count()
            }
            call.respondText(count.toString())
        }
    }
}
```

For remote configuration, the plugin preserves AWS source descriptors and lets an `AwsDatabaseSettingsResolver` supply final JDBC values. This keeps Ktor integration separate from concrete Secrets Manager or Parameter Store loading policy.

### Selective JDBC health and readiness

The 2.0.0 Exposed Ktor integration is opt-in. Add the backend-neutral core and the JDBC adapter only; do not add the compatibility `bluetape4k-exposed-ktor`
aggregator when the application does not use its legacy surface.

```kotlin
dependencies {
    implementation(platform("io.github.bluetape4k.exposed:bluetape4k-exposed-bom:<version>"))
    implementation("io.github.bluetape4k.exposed:bluetape4k-exposed-ktor-core")
    implementation("io.github.bluetape4k.exposed:bluetape4k-exposed-ktor-jdbc")
}
```

Until the shared catalog publishes dedicated `core`/`jdbc` aliases, the versionless coordinates above are resolved by the Exposed BOM. Replace them with the catalog aliases when that prerequisite lands.

Call `installAwsExposedHealthRoutes` explicitly after installing
`AwsExposedPlugin`:

```kotlin
import io.bluetape4k.aws.ktor.exposed.AwsExposedKtorHealthConfig
import io.bluetape4k.aws.ktor.exposed.installAwsExposedHealthRoutes
import kotlinx.coroutines.Dispatchers

fun Application.module() {
    install(AwsExposedPlugin) {
        defaultDatabase {
            url = "jdbc:postgresql://localhost:5432/orders"
            driverClassName = "org.postgresql.Driver"
            username = "orders"
        }
    }

    installAwsExposedHealthRoutes(
        AwsExposedKtorHealthConfig(
            blockingDispatcher = Dispatchers.IO,
        )
    )
}
```

`/healthz/exposed` is probe-free liveness. `/readyz/exposed` runs JDBC
`SELECT 1` on the supplied blocking dispatcher under one shared monotonic
`readinessProbeTimeout`; a failed probe returns a fixed `DOWN` response without JDBC URL, SQL, credentials, or exception details. The optional `meterRegistry`
records the core `backend`, `component`, `operation`, and `outcome` tags. The helper resolves the AWS registry handle when a request arrives and never owns the database, pool, dispatcher, registry, or shutdown lifecycle. The existing
`awsExposedTransaction` suspend block contract is unchanged.

```kotlin
install(AwsExposedPlugin) {
    settingsResolver = mySecretsManagerResolver
    defaultDatabase {
        secretSource("/prod/app/database") {
            prefix = "db"
        }
    }
}
```

Password values are represented by `AwsSecretString` after configuration and render as redacted in generated diagnostics.

### CloudWatch Options

| Option                  | Default | Description                                                                                  |
|-------------------------|--------:|----------------------------------------------------------------------------------------------|
| `namespace`             |  `null` | Default CloudWatch namespace for metric calls that omit a namespace.                         |
| `batchSize`             |  `1000` | CloudWatch metric batch size, validated as `1..1000`.                                        |
| `cloudWatchClient` |  `null` | Optional application-owned CloudWatch client. Injected clients are not closed by the plugin. |
| `cloudWatchOperations`  |  `null` | Optional application-owned operations facade, useful for tests or custom wrappers.           |

### CloudWatch Logs Options

| Option                           |           Default | Description                                                                                                |
|----------------------------------|------------------:|------------------------------------------------------------------------------------------------------------|
| `logGroupName` / `logStreamName` |            `null` | Default log stream identity for buffered publishing and default operations. Configure both together.       |
| `batchSize`                      |           `10000` | CloudWatch Logs event batch size, validated as `1..10000`.                                                 |
| `flushInterval`                  |              `5s` | Periodic flush interval for explicitly appended events. Empty buffers do not call AWS.                     |
| `shutdownFlushTimeout`           |              `5s` | Bounded shutdown flush timeout. Plugin-owned clients are closed even if flush times out.                   |
| `shutdownPolicy`                 | `WarnAndContinue` | Timeout policy. `ThrowOnTimeout` propagates `CloudWatchLogsShutdownTimeoutException` after client cleanup. |
| `shutdownObserver`               |            `none` | Optional observer for shutdown outcome and pending/dropped event counts.                                   |
| `createLogGroupOnStart`          |           `false` | Opt-in startup log group creation. Disabled by default.                                                    |
| `createLogStreamOnStart`         |           `false` | Opt-in startup log stream creation. Disabled by default.                                                   |
| `cloudWatchLogsClient`      |            `null` | Optional application-owned CloudWatch Logs client. Injected clients are not closed by the plugin.          |
| `cloudWatchLogsOperations`       |            `null` | Optional application-owned operations facade, useful for tests or custom wrappers.                         |

### SES And SNS Options

| Option                               |               Default | Description                                                                                    |
|--------------------------------------|----------------------:|------------------------------------------------------------------------------------------------|
| `SesKtorPlugin.defaultFrom`          |                `null` | Default sender for simple and template email requests that omit `from`.                        |
| `SesKtorPlugin.configurationSetName` |                `null` | Default SES configuration set for simple, template, and raw email requests.                    |
| `SesKtorPlugin.sesV2Client`       |                `null` | Optional application-owned AWS Kotlin SES v2 client. Injected clients are not closed by the plugin. |
| `SesKtorPlugin.sesOperations`        |                `null` | Optional application-owned SES operations facade, useful for tests or custom wrappers.         |
| `SnsKtorPlugin.topics`               |          `emptyMap()` | Named topic definitions used by `createConfiguredTopic`.                                       |
| `SnsKtorPlugin.snsClient`       |                `null` | Optional application-owned AWS Kotlin SNS client. Injected clients are not closed by the plugin.    |
| `SnsKtorPlugin.snsOperations`        |                `null` | Optional application-owned SNS operations facade, useful for tests or custom wrappers.         |
| `SnsKtorPlugin.snsHttpMessageParser` | strict default parser | Optional application-owned parser for SNS HTTP endpoint JSON.                                  |

### EventBridge Options

| Option                                         | Default | Description                                                                                         |
|------------------------------------------------|--------:|-----------------------------------------------------------------------------------------------------|
| `EventBridgeKtorPlugin.defaultEventBusName`    |  `null` | Default event bus for rule, target, and list calls that omit one.                                   |
| `EventBridgeKtorPlugin.eventBridgeClient` |  `null` | Optional application-owned AWS Kotlin EventBridge client. Injected clients are not closed by the plugin. |
| `EventBridgeKtorPlugin.eventBridgeOperations`  |  `null` | Optional application-owned EventBridge operations facade, useful for tests or custom wrappers.      |

### Kinesis And STS Options

| Option                                 |   Default | Description                                                                                     |
|----------------------------------------|----------:|-------------------------------------------------------------------------------------------------|
| `KinesisKtorPlugin.kinesisClient` |    `null` | Optional application-owned AWS Kotlin Kinesis client. Injected clients are not closed by the plugin. |
| `KinesisKtorPlugin.kinesisOperations`  |    `null` | Optional application-owned Kinesis operations facade, useful for tests or custom wrappers.      |
| `KinesisKtorPlugin.streams`            | empty map | Stream definitions used by `createConfiguredStream`.                                            |
| `StsKtorPlugin.stsClient`         |    `null` | Optional application-owned AWS Kotlin STS client. Injected clients are not closed by the plugin.     |
| `StsKtorPlugin.stsOperations`          |    `null` | Optional application-owned STS operations facade, useful for tests or custom wrappers.          |

### SQS Consumer Options

| Option                                       |           Default | Description                                                                                                                                                                            |
|----------------------------------------------|------------------:|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `queueUrl` / `queueName`                     |          required | Configure exactly one source queue identity.                                                                                                                                           |
| `coroutines`                                 |               `1` | Number of polling coroutines. The default dispatcher is `Dispatchers.IO.limitedParallelism(coroutines)`. Runtime backpressure limits in-flight handlers to `coroutines * maxMessages`. |
| `maxMessages`                                |              `10` | SQS receive batch size, validated as `1..10`.                                                                                                                                          |
| `waitTimeSeconds`                            |              `20` | Long-poll wait time, validated as `0..20`.                                                                                                                                             |
| `visibilityTimeoutSeconds`                   |            `null` | Optional receive visibility timeout. Required when visibility heartbeat is enabled.                                                                                                    |
| `deleteOnSuccess`                            |            `true` | Deletes the source message after the handler completes.                                                                                                                                |
| `conversionFailurePolicy`                    | `HandleAsFailure` | Chooses whether conversion failures use the failure path, delete the message, or leave it for redelivery.                                                                              |
| `failureVisibilityTimeoutSeconds`            |            `null` | Changes visibility after conversion or handler failure. Use `0` for immediate redelivery. Mutually exclusive with `failureVisibilityStrategy`.                                         |
| `failureVisibilityStrategy`                  |            `null` | Calculates failure visibility from message context, including `ApproximateReceiveCount`. Mutually exclusive with fixed failure visibility and manual DLQ forwarding.                   |
| `deadLetterQueueUrl` / `deadLetterQueueName` |            `null` | Optional manual DLQ forwarding. Mutually exclusive with fixed or strategy-based failure visibility.                                                                                    |
| `pollBackoff`                                |     `250ms -> 5s` | Exponential receive-loop backoff for transient SQS errors.                                                                                                                             |
| `visibilityHeartbeatSeconds`                 |            `null` | Periodically extends message visibility while the handler is running.                                                                                                                  |
| `shutdownTimeout`                            |             `30s` | Time to drain in-flight handlers before cancellation.                                                                                                                                  |
| `interceptor(...)`                           |              none | Registers receive, invoke, ack, and nack lifecycle hooks.                                                                                                                              |
| `observer(...)`                              |              none | Registers lightweight runtime observation events for metrics or tracing bridges.                                                                                                       |

### Failure And Shutdown Semantics

On success, the runtime deletes the message unless the handler already called
`SqsMessageContext.delete()` or `SqsMessageContext.ack()`. Set
`deleteOnSuccess = false` for manual acknowledgement and call `ack()` or
`nack(timeoutSeconds)` explicitly. On `CancellationException`, cancellation is rethrown and the message is not acknowledged.

For conversion failures, `conversionFailurePolicy` decides whether the runtime uses the same failure path as handler exceptions, deletes the source message, or leaves it untouched for SQS redelivery.

For conversion or handler failures routed to the failure path, precedence is:

1. If manual DLQ forwarding is configured, send the original body and message attributes to the DLQ, add `bluetape4k-*` original/error metadata within the SQS 10 message-attribute limit, then delete the source message.
2. Else if `failureVisibilityStrategy` is configured, calculate and change visibility from the failure context.
3. Else if `failureVisibilityTimeoutSeconds` is configured, change visibility.
4. Else leave the message for normal SQS redelivery or native redrive policy.

Manual DLQ forwarding is not an atomic SQS transaction. Prefer native SQS redrive policies when operationally possible; use manual forwarding when the handler must enrich failed messages before they move to a DLQ.

During shutdown the runtime stops new receives, waits for in-flight handlers up to `shutdownTimeout`, and cancels remaining handlers without deleting their messages.
