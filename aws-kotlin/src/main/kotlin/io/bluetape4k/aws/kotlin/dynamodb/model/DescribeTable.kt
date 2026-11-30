package io.bluetape4k.aws.kotlin.dynamodb.model

import aws.sdk.kotlin.services.dynamodb.model.DescribeTableRequest
import io.bluetape4k.support.requireNotBlank

/**
 * DSL 블록으로 DynamoDB [DescribeTableRequest]를 빌드합니다.
 *
 * ## 동작/계약
 * - [tableName]이 blank이면 `IllegalArgumentException`을 던진다.
 * - 기본 table name을 설정한 뒤 [builder]를 정확히 한 번 실행하므로 callback이 최종 값을 덮어쓸 수 있다.
 *
 * ```kotlin
 * val req = describeTableRequestOf("users")
 * // req.tableName == "users"
 * ```
 *
 * @param tableName 조회할 DynamoDB 테이블 이름 (blank이면 예외)
 * @param builder SDK 요청 필드를 설정하거나 table name을 덮어쓰는 DSL 블록
 */
inline fun describeTableRequestOf(
    tableName: String,
    crossinline builder: DescribeTableRequest.Builder.() -> Unit = {},
): DescribeTableRequest {
    tableName.requireNotBlank("tableName")

    return DescribeTableRequest {
        this.tableName = tableName

        builder()
    }
}
