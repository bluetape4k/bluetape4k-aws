package io.bluetape4k.aws.kotlin.dynamodb.model

import aws.sdk.kotlin.services.dynamodb.model.AttributeValue
import aws.sdk.kotlin.services.dynamodb.model.ReturnConsumedCapacity
import aws.sdk.kotlin.services.dynamodb.model.ReturnItemCollectionMetrics
import aws.sdk.kotlin.services.dynamodb.model.ReturnValue
import aws.sdk.kotlin.services.dynamodb.model.ReturnValuesOnConditionCheckFailure
import aws.sdk.kotlin.services.dynamodb.model.UpdateItemRequest
import io.bluetape4k.support.requireNotBlank
import io.bluetape4k.support.requireNotEmpty

/**
 * DSL 블록으로 DynamoDB [UpdateItemRequest]를 빌드합니다 ([AttributeValue] 키 오버로드).
 *
 * ## 동작/계약
 * - [tableName]이 blank이면 `IllegalArgumentException`을 던진다.
 * - [key]가 비어 있으면 `IllegalArgumentException`을 던진다.
 * - [updateExpression]이 blank이면 `IllegalArgumentException`을 던진다.
 * - [expressionAttributeValues]가 비어 있으면 `IllegalArgumentException`을 던진다.
 * - 기본 필드를 설정한 뒤 [builder]를 정확히 한 번 실행하므로 callback이 최종 필드를 덮어쓸 수 있다.
 *
 * ```kotlin
 * val req = updateItemRequestOf(
 *     tableName = "users",
 *     key = mapOf("id" to AttributeValue.S("u1")),
 *     updateExpression = "SET #name = :name",
 *     expressionAttributeValues = mapOf(":name" to AttributeValue.S("Alice")),
 * )
 * ```
 *
 * @param tableName 업데이트할 DynamoDB 테이블 이름 (blank이면 예외)
 * @param key 업데이트할 항목의 기본 키 맵 (비어 있으면 예외)
 * @param updateExpression 업데이트 표현식 (blank이면 예외)
 * @param expressionAttributeValues 표현식 값 치환 맵
 * @param expressionAttributeNames 표현식 이름 치환 맵
 * @param conditionExpression 업데이트 조건 표현식
 * @param returnValues 업데이트 전후 항목 반환 설정
 * @param returnConsumedCapacity 소비 용량 반환 수준
 * @param returnItemCollectionMetrics 항목 컬렉션 지표 반환 설정
 * @param returnValuesOnConditionCheckFailure 조건 실패 시 항목 반환 설정
 * @param builder 추가 필드를 설정하거나 기본 필드를 덮어쓰는 DSL 블록
 */
@JvmName("updateItemRequestOfAttributeValue")
inline fun updateItemRequestOf(
    tableName: String,
    key: Map<String, AttributeValue>,
    updateExpression: String,
    expressionAttributeValues: Map<String, AttributeValue>,
    expressionAttributeNames: Map<String, String>? = null,
    conditionExpression: String? = null,
    returnValues: ReturnValue? = null,
    returnConsumedCapacity: ReturnConsumedCapacity? = null,
    returnItemCollectionMetrics: ReturnItemCollectionMetrics? = null,
    returnValuesOnConditionCheckFailure: ReturnValuesOnConditionCheckFailure? = null,
    crossinline builder: UpdateItemRequest.Builder.() -> Unit = {},
): UpdateItemRequest {
    tableName.requireNotBlank("tableName")
    key.requireNotEmpty("key")
    updateExpression.requireNotBlank("updateExpression")
    expressionAttributeValues.requireNotEmpty("expressionAttributeValues")

    return UpdateItemRequest {
        this.tableName = tableName
        this.key = key
        this.updateExpression = updateExpression
        this.expressionAttributeValues = expressionAttributeValues
        this.expressionAttributeNames = expressionAttributeNames
        this.conditionExpression = conditionExpression
        this.returnValues = returnValues
        this.returnConsumedCapacity = returnConsumedCapacity
        this.returnItemCollectionMetrics = returnItemCollectionMetrics
        this.returnValuesOnConditionCheckFailure = returnValuesOnConditionCheckFailure

        builder()
    }
}

/**
 * DSL 블록으로 DynamoDB [UpdateItemRequest]를 빌드합니다 (Any? 키 오버로드).
 *
 * [key]의 값은 [toAttributeValueMap]으로 자동 변환되며, 나머지 동작과 callback 우선순위는
 * [updateItemRequestOf]의 [AttributeValue] 오버로드와 같다.
 *
 * @param tableName 업데이트할 DynamoDB 테이블 이름 (blank이면 예외)
 * @param key 업데이트할 항목의 기본 키 맵 (비어 있으면 예외, 자동 변환)
 * @param updateExpression 업데이트 표현식 (blank이면 예외)
 * @param expressionAttributeValues 표현식 값 치환 맵 (비어 있으면 예외)
 * @param expressionAttributeNames 표현식 이름 치환 맵
 * @param conditionExpression 업데이트 조건 표현식
 * @param returnValues 업데이트 전후 항목 반환 설정
 * @param returnConsumedCapacity 소비 용량 반환 수준
 * @param returnItemCollectionMetrics 항목 컬렉션 지표 반환 설정
 * @param returnValuesOnConditionCheckFailure 조건 실패 시 항목 반환 설정
 * @param builder 추가 필드를 설정하거나 기본 필드를 덮어쓰는 DSL 블록
 */
@JvmName("updateItemRequestOfAny")
inline fun updateItemRequestOf(
    tableName: String,
    key: Map<String, Any?>,
    updateExpression: String,
    expressionAttributeValues: Map<String, AttributeValue>,
    expressionAttributeNames: Map<String, String>? = null,
    conditionExpression: String? = null,
    returnValues: ReturnValue? = null,
    returnConsumedCapacity: ReturnConsumedCapacity? = null,
    returnItemCollectionMetrics: ReturnItemCollectionMetrics? = null,
    returnValuesOnConditionCheckFailure: ReturnValuesOnConditionCheckFailure? = null,
    crossinline builder: UpdateItemRequest.Builder.() -> Unit = {},
): UpdateItemRequest = updateItemRequestOf(
    tableName = tableName,
    key = key.toAttributeValueMap(),
    updateExpression = updateExpression,
    expressionAttributeValues = expressionAttributeValues,
    expressionAttributeNames = expressionAttributeNames,
    conditionExpression = conditionExpression,
    returnValues = returnValues,
    returnConsumedCapacity = returnConsumedCapacity,
    returnItemCollectionMetrics = returnItemCollectionMetrics,
    returnValuesOnConditionCheckFailure = returnValuesOnConditionCheckFailure,
    builder = builder,
)
