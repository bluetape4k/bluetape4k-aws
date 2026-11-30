package io.bluetape4k.aws.s3.model

import io.bluetape4k.support.requireNotBlank
import software.amazon.awssdk.services.s3.model.CopyObjectRequest

/**
 * [CopyObjectRequest]를 AWS SDK 빌더 DSL로 생성합니다.
 *
 * 이 함수는 필수 필드를 강제하지 않는 일반 빌더 경로입니다. 요청에 필요한
 * 필드는 callback에서 설정하고, [copyObjectRequestOf]는 일반적인 버킷·키 복사
 * 경로에 사용하세요.
 *
 * 예제:
 * ```kotlin
 * val request = copyObjectRequest {
 *     copySource("source-bucket/docs/readme.txt")
 *     destinationBucket("destination-bucket")
 *     destinationKey("archive/readme.txt")
 * }
 * ```
 */
inline fun copyObjectRequest(
    builder: CopyObjectRequest.Builder.() -> Unit = {},
): CopyObjectRequest =
    CopyObjectRequest.builder()
        .apply(builder)
        .build()

/**
 * 원본·대상 버킷과 키로 [CopyObjectRequest]를 생성합니다.
 *
 * 네 개의 식별자는 먼저 적용되고 [builder] callback은 마지막에 한 번 실행됩니다.
 * 따라서 callback에서 `destinationKey`, `metadataDirective` 같은 SDK 필드를
 * 최종값으로 덮어쓸 수 있지만, 네 개의 필수 식별자는 callback 적용 후에도
 * blank가 아니어야 합니다. `copySource`는 SDK가 제공하는 대체 원본 표기이며
 * `sourceBucket`·`sourceKey`와 상호 배타적입니다. `copySource` 경로에서도
 * `destinationBucket`·`destinationKey`는 별도로 필요하므로, 이를 사용하려면
 * [copyObjectRequest]의 builder-only 경로에서 대상 필드를 설정하세요.
 *
 * 예제:
 * ```kotlin
 * val request = copyObjectRequestOf(
 *     sourceBucket = "source-bucket",
 *     sourceKey = "docs/readme.txt",
 *     destinationBucket = "destination-bucket",
 *     destinationKey = "archive/readme.txt",
 * ) {
 *     metadataDirective("REPLACE")
 * }
 * ```
 */
inline fun copyObjectRequestOf(
    sourceBucket: String,
    sourceKey: String,
    destinationBucket: String,
    destinationKey: String,
    builder: CopyObjectRequest.Builder.() -> Unit = {},
): CopyObjectRequest {
    sourceBucket.requireNotBlank("sourceBucket")
    sourceKey.requireNotBlank("sourceKey")
    destinationBucket.requireNotBlank("destinationBucket")
    destinationKey.requireNotBlank("destinationKey")

    val request = copyObjectRequest {
        sourceBucket(sourceBucket)
        sourceKey(sourceKey)
        destinationBucket(destinationBucket)
        destinationKey(destinationKey)
        builder()
    }

    request.sourceBucket().requireNotBlank("sourceBucket")
    request.sourceKey().requireNotBlank("sourceKey")
    request.destinationBucket().requireNotBlank("destinationBucket")
    request.destinationKey().requireNotBlank("destinationKey")
    return request
}
