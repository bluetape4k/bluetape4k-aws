@file:Suppress("TooManyFunctions")

package io.bluetape4k.aws.s3vectors.model

import io.bluetape4k.support.requireNotBlank
import software.amazon.awssdk.services.s3vectors.model.GetIndexRequest
import software.amazon.awssdk.services.s3vectors.model.GetVectorBucketRequest
import software.amazon.awssdk.services.s3vectors.model.GetVectorsRequest
import software.amazon.awssdk.services.s3vectors.model.ListIndexesRequest
import software.amazon.awssdk.services.s3vectors.model.ListVectorBucketsRequest
import software.amazon.awssdk.services.s3vectors.model.ListVectorsRequest
import software.amazon.awssdk.services.s3vectors.model.PutInputVector
import software.amazon.awssdk.services.s3vectors.model.PutVectorsRequest
import software.amazon.awssdk.services.s3vectors.model.QueryVectorsRequest
import software.amazon.awssdk.services.s3vectors.model.VectorData

/**
 * AWS SDK for Java v2의 `s3vectors` 모델을 위한 Kotlin request builder DSL입니다.
 *
 * `bluetape4k-aws-java`는 `s3vectors` SDK를 `compileOnly`로 노출하므로 실제 호출을
 * 수행하는 애플리케이션은 `software.amazon.awssdk:s3vectors` runtime dependency를
 * 별도로 제공해야 합니다. `PutInputVector`와 `VectorData` 같은 중첩 모델 및 metadata는
 * AWS SDK native builder를 그대로 사용하고, 이 helper는 request-level 필드와 selector를
 * 검증합니다.
 */

/** [ListVectorBucketsRequest]를 DSL로 생성합니다. */
inline fun listVectorBucketsRequest(
    builder: ListVectorBucketsRequest.Builder.() -> Unit = {},
): ListVectorBucketsRequest = ListVectorBucketsRequest.builder()
    .apply(builder)
    .build()

/** 선택적인 pagination/filter 필드를 포함해 [ListVectorBucketsRequest]를 생성합니다. */
inline fun listVectorBucketsRequestOf(
    maxResults: Int? = null,
    nextToken: String? = null,
    prefix: String? = null,
    builder: ListVectorBucketsRequest.Builder.() -> Unit = {},
): ListVectorBucketsRequest = listVectorBucketsRequest {
    maxResults?.let(::maxResults)
    nextToken?.let(::nextToken)
    prefix?.let(::prefix)
    builder()
}

/**
 * [GetVectorBucketRequest]를 DSL로 생성합니다.
 *
 * SDK builder 필드만 적용합니다. `vectorBucketName` 또는 `vectorBucketArn` selector와
 * helper-owned 필드 검증이 필요하면 [getVectorBucketRequestOf]를 사용하세요.
 */
inline fun getVectorBucketRequest(
    builder: GetVectorBucketRequest.Builder.() -> Unit = {},
): GetVectorBucketRequest = GetVectorBucketRequest.builder()
    .apply(builder)
    .build()

/** [vectorBucketName]으로 [GetVectorBucketRequest]를 생성합니다. */
inline fun getVectorBucketRequestOf(
    vectorBucketName: String,
    builder: GetVectorBucketRequest.Builder.() -> Unit = {},
): GetVectorBucketRequest = getVectorBucketRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    vectorBucketName(vectorBucketName)
    builder()
}.also { it.validateVectorBucketSelector() }

/**
 * [ListIndexesRequest]를 DSL로 생성합니다.
 *
 * SDK builder 필드만 적용합니다. `vectorBucketName` 또는 `vectorBucketArn` selector 검증이
 * 필요하면 [listIndexesRequestOf]를 사용하세요.
 */
inline fun listIndexesRequest(
    builder: ListIndexesRequest.Builder.() -> Unit = {},
): ListIndexesRequest = ListIndexesRequest.builder()
    .apply(builder)
    .build()

/** [vectorBucketName]으로 [ListIndexesRequest]를 생성합니다. */
inline fun listIndexesRequestOf(
    vectorBucketName: String,
    builder: ListIndexesRequest.Builder.() -> Unit = {},
): ListIndexesRequest = listIndexesRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    vectorBucketName(vectorBucketName)
    builder()
}.also { it.validateVectorBucketSelector() }

/**
 * [GetIndexRequest]를 DSL로 생성합니다.
 *
 * SDK builder 필드만 적용합니다. `indexArn` 또는 `vectorBucketName` + `indexName` selector
 * 검증이 필요하면 [getIndexRequestOf]를 사용하세요.
 */
inline fun getIndexRequest(
    builder: GetIndexRequest.Builder.() -> Unit = {},
): GetIndexRequest = GetIndexRequest.builder()
    .apply(builder)
    .build()

/** [vectorBucketName]과 [indexName]으로 [GetIndexRequest]를 생성합니다. */
inline fun getIndexRequestOf(
    vectorBucketName: String,
    indexName: String,
    builder: GetIndexRequest.Builder.() -> Unit = {},
): GetIndexRequest = getIndexRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    indexName.requireNotBlank("indexName")
    vectorBucketName(vectorBucketName)
    indexName(indexName)
    builder()
}.also { it.validateIndexSelector() }

/**
 * [PutVectorsRequest]를 DSL로 생성합니다.
 *
 * `vectors` 내부의 key/data/metadata는 [PutInputVector] native builder의 책임이며,
 * helper-owned 필수 selector와 하나 이상의 vector 검증이 필요하면 [putVectorsRequestOf]를
 * 사용하세요.
 *
 * ```kotlin
 * val request = putVectorsRequestOf("vectors", "semantic", vectors) {
 *     returnData(true)
 * }
 * ```
 */
inline fun putVectorsRequest(
    builder: PutVectorsRequest.Builder.() -> Unit = {},
): PutVectorsRequest = PutVectorsRequest.builder()
    .apply(builder)
    .build()

/**
 * [vectorBucketName], [indexName], [vectors]로 [PutVectorsRequest]를 생성합니다.
 * `software.amazon.awssdk:s3vectors` runtime dependency는 애플리케이션이 제공합니다.
 */
inline fun putVectorsRequestOf(
    vectorBucketName: String,
    indexName: String,
    vectors: Collection<PutInputVector>,
    builder: PutVectorsRequest.Builder.() -> Unit = {},
): PutVectorsRequest = putVectorsRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    indexName.requireNotBlank("indexName")
    require(vectors.isNotEmpty()) { "vectors must not be empty" }
    vectorBucketName(vectorBucketName)
    indexName(indexName)
    vectors(vectors)
    builder()
}.also { it.validatePutVectors() }

/**
 * [GetVectorsRequest]를 DSL로 생성합니다.
 *
 * SDK builder 필드만 적용합니다. selector와 하나 이상의 key 검증이 필요하면
 * [getVectorsRequestOf]를 사용하세요.
 */
inline fun getVectorsRequest(
    builder: GetVectorsRequest.Builder.() -> Unit = {},
): GetVectorsRequest = GetVectorsRequest.builder()
    .apply(builder)
    .build()

/** [vectorBucketName], [indexName], [keys]로 [GetVectorsRequest]를 생성합니다. */
inline fun getVectorsRequestOf(
    vectorBucketName: String,
    indexName: String,
    keys: Collection<String>,
    builder: GetVectorsRequest.Builder.() -> Unit = {},
): GetVectorsRequest = getVectorsRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    indexName.requireNotBlank("indexName")
    keys.requireKeys()
    vectorBucketName(vectorBucketName)
    indexName(indexName)
    keys(keys)
    builder()
}.also { it.validateGetVectors() }

/**
 * [ListVectorsRequest]를 DSL로 생성합니다.
 *
 * SDK builder 필드만 적용합니다. `indexArn` 또는 `vectorBucketName` + `indexName` selector
 * 검증이 필요하면 [listVectorsRequestOf]를 사용하세요.
 */
inline fun listVectorsRequest(
    builder: ListVectorsRequest.Builder.() -> Unit = {},
): ListVectorsRequest = ListVectorsRequest.builder()
    .apply(builder)
    .build()

/** [vectorBucketName]과 [indexName]으로 [ListVectorsRequest]를 생성합니다. */
inline fun listVectorsRequestOf(
    vectorBucketName: String,
    indexName: String,
    builder: ListVectorsRequest.Builder.() -> Unit = {},
): ListVectorsRequest = listVectorsRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    indexName.requireNotBlank("indexName")
    vectorBucketName(vectorBucketName)
    indexName(indexName)
    builder()
}.also { it.validateIndexSelector() }

/**
 * [QueryVectorsRequest]를 DSL로 생성합니다.
 *
 * SDK builder 필드만 적용합니다. selector, `topK >= 1`, `queryVector` 검증과
 * vector dimension/float32 값의 의미 검증이 필요하면 [queryVectorsRequestOf]를 사용하세요.
 *
 * ```kotlin
 * val request = queryVectorsRequestOf("vectors", "semantic", 5, queryVector) {
 *     returnMetadata(true)
 * }
 * ```
 */
inline fun queryVectorsRequest(
    builder: QueryVectorsRequest.Builder.() -> Unit = {},
): QueryVectorsRequest = QueryVectorsRequest.builder()
    .apply(builder)
    .build()

/**
 * [vectorBucketName], [indexName], [topK], [queryVector]로 [QueryVectorsRequest]를 생성합니다.
 * `software.amazon.awssdk:s3vectors` runtime dependency는 애플리케이션이 제공합니다.
 */
inline fun queryVectorsRequestOf(
    vectorBucketName: String,
    indexName: String,
    topK: Int,
    queryVector: VectorData,
    builder: QueryVectorsRequest.Builder.() -> Unit = {},
): QueryVectorsRequest = queryVectorsRequest {
    vectorBucketName.requireNotBlank("vectorBucketName")
    indexName.requireNotBlank("indexName")
    require(topK > 0) { "topK must be greater than zero" }
    vectorBucketName(vectorBucketName)
    indexName(indexName)
    topK(topK)
    queryVector(queryVector)
    builder()
}.also { it.validateQueryVectors() }

@PublishedApi
internal fun GetVectorBucketRequest.validateVectorBucketSelector() {
    requireVectorBucketSelector(vectorBucketName(), vectorBucketArn())
}

@PublishedApi
internal fun ListIndexesRequest.validateVectorBucketSelector() {
    requireVectorBucketSelector(vectorBucketName(), vectorBucketArn())
}

@PublishedApi
internal fun requireVectorBucketSelector(
    vectorBucketName: String?,
    vectorBucketArn: String?,
) {
    vectorBucketName.requireSelector("vectorBucketName")
    vectorBucketArn.requireSelector("vectorBucketArn")
    val byName = vectorBucketName != null
    val byArn = vectorBucketArn != null
    require(byName.xor(byArn)) {
        "vectorBucketName or vectorBucketArn must be provided exclusively"
    }
}

@PublishedApi
internal fun GetIndexRequest.validateIndexSelector() {
    requireIndexSelector(vectorBucketName(), indexName(), indexArn())
}

@PublishedApi
internal fun ListVectorsRequest.validateIndexSelector() {
    requireIndexSelector(vectorBucketName(), indexName(), indexArn())
}

@PublishedApi
internal fun requireIndexSelector(
    vectorBucketName: String?,
    indexName: String?,
    indexArn: String?,
) {
    vectorBucketName.requireSelector("vectorBucketName")
    indexName.requireSelector("indexName")
    indexArn.requireSelector("indexArn")
    val byArn = indexArn != null
    val byName = vectorBucketName != null && indexName != null
    require(byArn.xor(byName)) {
        "indexArn or vectorBucketName and indexName must be provided exclusively"
    }
    if (byArn) {
        require(vectorBucketName == null && indexName == null) {
            "indexArn must not be mixed with vectorBucketName or indexName"
        }
    }
}

@PublishedApi
internal fun PutVectorsRequest.validatePutVectors() {
    requireIndexSelector(vectorBucketName(), indexName(), indexArn())
    require(hasVectors() && vectors().isNotEmpty()) { "vectors must not be empty" }
}

@PublishedApi
internal fun GetVectorsRequest.validateGetVectors() {
    requireIndexSelector(vectorBucketName(), indexName(), indexArn())
    require(hasKeys() && keys().isNotEmpty()) { "keys must not be empty" }
    keys().forEachIndexed { index, key ->
        key.requireNotBlank("keys[$index]")
    }
}

@PublishedApi
internal fun QueryVectorsRequest.validateQueryVectors() {
    requireIndexSelector(vectorBucketName(), indexName(), indexArn())
    val topK = topK()
    require(topK != null && topK > 0) { "topK must be greater than zero" }
    require(queryVector() != null) { "queryVector must not be null" }
}

@PublishedApi
internal fun Collection<String>.requireKeys() {
    require(isNotEmpty()) { "keys must not be empty" }
    forEachIndexed { index, key ->
        key.requireNotBlank("keys[$index]")
    }
}

@PublishedApi
internal fun String?.requireSelector(field: String) {
    require(this == null || !isNullOrBlank()) {
        "$field must not be blank when provided"
    }
}
