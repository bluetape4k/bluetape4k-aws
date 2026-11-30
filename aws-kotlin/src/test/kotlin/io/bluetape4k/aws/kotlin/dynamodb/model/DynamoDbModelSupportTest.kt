package io.bluetape4k.aws.kotlin.dynamodb.model

import aws.sdk.kotlin.services.dynamodb.model.AttributeValue
import aws.sdk.kotlin.services.dynamodb.model.KeyType
import aws.sdk.kotlin.services.dynamodb.model.ReturnConsumedCapacity
import aws.sdk.kotlin.services.dynamodb.model.ReturnItemCollectionMetrics
import aws.sdk.kotlin.services.dynamodb.model.ReturnValue
import aws.sdk.kotlin.services.dynamodb.model.ReturnValuesOnConditionCheckFailure
import aws.sdk.kotlin.services.dynamodb.model.ScalarAttributeType
import aws.sdk.kotlin.services.dynamodb.model.WriteRequest
import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldBeEqualTo
import io.bluetape4k.assertions.shouldBeNull
import io.bluetape4k.assertions.shouldBeTrue
import io.bluetape4k.assertions.shouldNotBeNull
import io.bluetape4k.logging.KLogging
import org.junit.jupiter.api.Test

class DynamoDbModelSupportTest {

    companion object: KLogging()

    @Test
    fun `createTableRequestOf는 tableName과 class를 설정한다`() {
        val request = createTableRequestOf(tableName = "test-table")

        request.tableName shouldBeEqualTo "test-table"
    }

    @Test
    fun `putItemRequestOf any-map은 attribute value로 변환한다`() {
        val request = putItemRequestOf(
            tableName = "test-table",
            item = mapOf("id" to "1", "age" to 10),
            returnValues = ReturnValue.AllOld,
        )

        request.tableName shouldBeEqualTo "test-table"
        request.returnValues shouldBeEqualTo ReturnValue.AllOld
        request.item.shouldNotBeNull()["id"] shouldBeEqualTo AttributeValue.S("1")
        request.item.shouldNotBeNull()["age"] shouldBeEqualTo AttributeValue.N("10")
    }

    @Test
    fun `scanRequestOf any-map은 exclusiveStartKey를 변환한다`() {
        val request = scanRequestOf(
            tableName = "test-table",
            exclusiveStartKey = mapOf("id" to "1"),
        )

        request.exclusiveStartKey?.get("id") shouldBeEqualTo AttributeValue.S("1")
    }

    @Test
    fun `queryRequestOf any-map은 exclusiveStartKey를 변환한다`() {
        val request = queryRequestOf(
            tableName = "test-table",
            exclusiveStartKey = mapOf("id" to "1"),
        )

        request.exclusiveStartKey?.get("id") shouldBeEqualTo AttributeValue.S("1")
    }

    @Test
    fun `updateOf any-map은 key를 변환한다`() {
        val request = updateOf(
            tableName = "test-table",
            key = mapOf("id" to "1"),
            updateExpression = "SET #name = :name",
            expressionAttributeValues = mapOf(":name" to AttributeValue.S("debop")),
            expressionAttributeNames = mapOf("#name" to "name"),
        )

        request.key["id"] shouldBeEqualTo AttributeValue.S("1")
        request.updateExpression shouldBeEqualTo "SET #name = :name"
    }

    @Test
    fun `batchWriteItemRequestOf는 requestItems를 설정한다`() {
        val writeRequest = WriteRequest {
            putRequest { item = mapOf("id" to AttributeValue.S("1")) }
        }

        val request = batchWriteItemRequestOf(
            mapOf("test-table" to listOf(writeRequest))
        )

        request.requestItems.shouldNotBeNull()["test-table"]?.size shouldBeEqualTo 1
    }

    @Test
    fun `attributeDefinition 계열 함수는 타입을 설정한다`() {
        val stringAttr = "id".stringAttributeDefinition()
        val numberAttr = "age".numberAttributeDefinition()
        val binaryAttr = "payload".binaryAttributeDefinition()

        stringAttr.attributeName shouldBeEqualTo "id"
        stringAttr.attributeType shouldBeEqualTo ScalarAttributeType.S
        numberAttr.attributeType shouldBeEqualTo ScalarAttributeType.N
        binaryAttr.attributeType shouldBeEqualTo ScalarAttributeType.B
    }

    @Test
    fun `attributeDefinitionOf는 빈 이름을 허용하지 않는다`() {
        assertFailsWith<IllegalArgumentException> {
            attributeDefinitionOf(" ", ScalarAttributeType.S)
        }
    }

    @Test
    fun `toAttributeValueMap은 키를 문자열로 변환한다`() {
        val attrMap = mapOf(100 to "value", true to 1).toAttributeValueMap()

        attrMap["100"] shouldBeEqualTo AttributeValue.S("value")
        attrMap["true"] shouldBeEqualTo AttributeValue.N("1")
    }

    @Test
    fun `getItemRequestOf any-map은 key를 AttributeValue로 변환한다`() {
        val request = getItemRequestOf(
            attributesToGet = listOf("id"),
            consistentRead = true,
            key = mapOf("id" to "a-1"),
        )

        request.attributesToGet shouldBeEqualTo listOf("id")
        request.consistentRead.shouldNotBeNull().shouldBeTrue()
        request.key?.get("id") shouldBeEqualTo AttributeValue.S("a-1")
    }

    @Test
    fun `deleteItemRequestOf는 필수 필드와 선택 scalar를 설정하고 builder override를 지원한다`() {
        var callbackCount = 0
        val request = deleteItemRequestOf(
            tableName = "test-table",
            key = mapOf("id" to AttributeValue.S("source")),
            returnValues = ReturnValue.AllOld,
            returnConsumedCapacity = ReturnConsumedCapacity.Total,
            returnItemCollectionMetrics = ReturnItemCollectionMetrics.Size,
            returnValuesOnConditionCheckFailure = ReturnValuesOnConditionCheckFailure.AllOld,
        ) {
            callbackCount++
            conditionExpression = "attribute_exists(#id)"
            key = mapOf("id" to AttributeValue.S("override"))
        }

        callbackCount shouldBeEqualTo 1
        request.tableName shouldBeEqualTo "test-table"
        request.key?.get("id") shouldBeEqualTo AttributeValue.S("override")
        request.returnValues shouldBeEqualTo ReturnValue.AllOld
        request.returnConsumedCapacity shouldBeEqualTo ReturnConsumedCapacity.Total
        request.returnItemCollectionMetrics shouldBeEqualTo ReturnItemCollectionMetrics.Size
        request.returnValuesOnConditionCheckFailure shouldBeEqualTo ReturnValuesOnConditionCheckFailure.AllOld
        request.conditionExpression shouldBeEqualTo "attribute_exists(#id)"
    }

    @Test
    fun `deleteItemRequestOf Any 키는 AttributeValue로 변환한다`() {
        val request = deleteItemRequestOf(
            tableName = "test-table",
            key = mapOf("id" to "source", "version" to 2),
        )

        request.key?.get("id") shouldBeEqualTo AttributeValue.S("source")
        request.key?.get("version") shouldBeEqualTo AttributeValue.N("2")
    }

    @Test
    fun `deleteItemRequestOf는 blank tableName과 빈 key를 거부한다`() {
        assertFailsWith<IllegalArgumentException> {
            deleteItemRequestOf(" ", mapOf("id" to AttributeValue.S("u1")))
        }
        assertFailsWith<IllegalArgumentException> {
            deleteItemRequestOf("test-table", emptyMap<String, AttributeValue>())
        }
    }

    @Test
    fun `updateItemRequestOf는 필수 표현식과 선택 필드를 설정하고 builder override를 지원한다`() {
        var callbackCount = 0
        val request = updateItemRequestOf(
            tableName = "test-table",
            key = mapOf("id" to AttributeValue.S("source")),
            updateExpression = "SET #name = :name",
            expressionAttributeValues = mapOf(":name" to AttributeValue.S("Alice")),
            expressionAttributeNames = mapOf("#name" to "name"),
            conditionExpression = "attribute_exists(#id)",
            returnValues = ReturnValue.AllNew,
            returnConsumedCapacity = ReturnConsumedCapacity.Total,
            returnItemCollectionMetrics = ReturnItemCollectionMetrics.Size,
            returnValuesOnConditionCheckFailure = ReturnValuesOnConditionCheckFailure.AllOld,
        ) {
            callbackCount++
            key = mapOf("id" to AttributeValue.S("override"))
            conditionExpression = "attribute_exists(#override)"
        }

        callbackCount shouldBeEqualTo 1
        request.tableName shouldBeEqualTo "test-table"
        request.key.shouldNotBeNull()["id"] shouldBeEqualTo AttributeValue.S("override")
        request.updateExpression shouldBeEqualTo "SET #name = :name"
        request.expressionAttributeValues?.get(":name") shouldBeEqualTo AttributeValue.S("Alice")
        request.expressionAttributeNames?.get("#name") shouldBeEqualTo "name"
        request.conditionExpression shouldBeEqualTo "attribute_exists(#override)"
        request.returnValues shouldBeEqualTo ReturnValue.AllNew
        request.returnConsumedCapacity shouldBeEqualTo ReturnConsumedCapacity.Total
        request.returnItemCollectionMetrics shouldBeEqualTo ReturnItemCollectionMetrics.Size
        request.returnValuesOnConditionCheckFailure shouldBeEqualTo ReturnValuesOnConditionCheckFailure.AllOld
    }

    @Test
    fun `updateItemRequestOf Any 키는 AttributeValue로 변환한다`() {
        val request = updateItemRequestOf(
            tableName = "test-table",
            key = mapOf("id" to "source"),
            updateExpression = "SET #name = :name",
            expressionAttributeValues = mapOf(":name" to AttributeValue.S("Alice")),
            expressionAttributeNames = mapOf("#name" to "name"),
        )

        request.key.shouldNotBeNull()["id"] shouldBeEqualTo AttributeValue.S("source")
    }

    @Test
    fun `updateItemRequestOf는 blank tableName과 key와 updateExpression을 거부한다`() {
        val values = mapOf(":name" to AttributeValue.S("Alice"))
        assertFailsWith<IllegalArgumentException> {
            updateItemRequestOf(" ", mapOf("id" to AttributeValue.S("u1")), "SET #name = :name", values)
        }
        assertFailsWith<IllegalArgumentException> {
            updateItemRequestOf("test-table", emptyMap(), "SET #name = :name", values)
        }
        assertFailsWith<IllegalArgumentException> {
            updateItemRequestOf("test-table", mapOf("id" to AttributeValue.S("u1")), " ", values)
        }
        assertFailsWith<IllegalArgumentException> {
            updateItemRequestOf(
                "test-table",
                mapOf("id" to AttributeValue.S("u1")),
                "SET #name = :name",
                emptyMap(),
            )
        }
    }

    @Test
    fun `describeTableRequestOf는 tableName과 builder override를 지원한다`() {
        var callbackCount = 0
        val request = describeTableRequestOf("source-table") {
            callbackCount++
            tableName = "override-table"
        }

        callbackCount shouldBeEqualTo 1
        request.tableName shouldBeEqualTo "override-table"

        assertFailsWith<IllegalArgumentException> {
            describeTableRequestOf(" ")
        }
    }

    @Test
    fun `deleteTableRequestOf는 tableName을 설정하고 검증한다`() {
        val request = deleteTableRequestOf("test-table")
        request.tableName shouldBeEqualTo "test-table"

        assertFailsWith<IllegalArgumentException> {
            deleteTableRequestOf(" ")
        }
    }

    @Test
    fun `partitionKey와 sortKey는 올바른 key type을 설정한다`() {
        "pk".partitionKey().keyType shouldBeEqualTo KeyType.Hash
        "sk".sortKey().keyType shouldBeEqualTo KeyType.Range
    }

    @Test
    fun `writeRequestOf는 put과 delete를 각각 생성한다`() {
        val putRequest = putRequestOf(mapOf("id" to "1"))
        val putWriteRequest = writeRequestOf(putRequest)
        putWriteRequest.putRequest.shouldNotBeNull()
        putWriteRequest.deleteRequest.shouldBeNull()

        val deleteRequest = deleteRequestOf(mapOf("id" to "1"))
        val deleteWriteRequest = writeRequestOf(deleteRequest = deleteRequest)
        deleteWriteRequest.deleteRequest.shouldNotBeNull()
        deleteWriteRequest.putRequest.shouldBeNull()
    }

    @Test
    fun `putRequestOf any-map은 item을 attribute value로 변환한다`() {
        val request = putRequestOf(mapOf("id" to "source"))

        request.item["id"] shouldBeEqualTo AttributeValue.S("source")
    }

    @Test
    fun `putRequestOf any-map은 builder callback으로 item을 override한다`() {
        var callbackCount = 0
        val request = putRequestOf(mapOf("id" to "source")) {
            callbackCount++
            item = mapOf("id" to AttributeValue.S("override"))
        }

        callbackCount shouldBeEqualTo 1
        request.item["id"] shouldBeEqualTo AttributeValue.S("override")
    }

    @Test
    fun `putRequestOf attribute-value map은 기본 item과 builder override를 지원한다`() {
        val source = mapOf("id" to AttributeValue.S("source"))
        val defaultRequest = putRequestOf(source)

        defaultRequest.item["id"] shouldBeEqualTo AttributeValue.S("source")

        var callbackCount = 0
        val overriddenRequest = putRequestOf(source) {
            callbackCount++
            item = mapOf("id" to AttributeValue.S("override"))
        }

        callbackCount shouldBeEqualTo 1
        overriddenRequest.item["id"] shouldBeEqualTo AttributeValue.S("override")
    }

    @Test
    fun `writePutRequestOf any-map은 nested request를 먼저 설정하고 builder를 한 번 실행한다`() {
        val defaultRequest = writePutRequestOf(mapOf("id" to "source"))
        defaultRequest.putRequest.shouldNotBeNull().item["id"] shouldBeEqualTo AttributeValue.S("source")

        var callbackCount = 0
        val overriddenRequest = writePutRequestOf(mapOf("id" to "source")) {
            callbackCount++
            putRequest = putRequestOf(mapOf("id" to AttributeValue.S("override")))
        }

        callbackCount shouldBeEqualTo 1
        overriddenRequest.putRequest.shouldNotBeNull().item["id"] shouldBeEqualTo AttributeValue.S("override")
    }

    @Test
    fun `writePutRequestOf attribute-value map은 nested builder override를 지원한다`() {
        val source = mapOf("id" to AttributeValue.S("source"))
        val defaultRequest = writePutRequestOf(source)

        defaultRequest.putRequest.shouldNotBeNull().item["id"] shouldBeEqualTo AttributeValue.S("source")

        var callbackCount = 0
        val overriddenRequest = writePutRequestOf(source) {
            callbackCount++
            putRequest = putRequestOf(mapOf("id" to AttributeValue.S("override")))
        }

        callbackCount shouldBeEqualTo 1
        overriddenRequest.putRequest.shouldNotBeNull().item["id"] shouldBeEqualTo AttributeValue.S("override")
    }

    @Test
    fun `writeDeleteRequestOf any-map은 nested request를 먼저 설정하고 builder를 한 번 실행한다`() {
        val defaultRequest = writeDeleteRequestOf(mapOf("id" to "source"))
        defaultRequest.deleteRequest.shouldNotBeNull().key["id"] shouldBeEqualTo AttributeValue.S("source")

        var callbackCount = 0
        val overriddenRequest = writeDeleteRequestOf(mapOf("id" to "source")) {
            callbackCount++
            deleteRequest = deleteRequestOf(mapOf("id" to AttributeValue.S("override")))
        }

        callbackCount shouldBeEqualTo 1
        overriddenRequest.deleteRequest.shouldNotBeNull().key["id"] shouldBeEqualTo AttributeValue.S("override")
    }

    @Test
    fun `writeDeleteRequestOf attribute-value map은 nested builder override를 지원한다`() {
        val source = mapOf("id" to AttributeValue.S("source"))
        val defaultRequest = writeDeleteRequestOf(source)

        defaultRequest.deleteRequest.shouldNotBeNull().key["id"] shouldBeEqualTo AttributeValue.S("source")

        var callbackCount = 0
        val overriddenRequest = writeDeleteRequestOf(source) {
            callbackCount++
            deleteRequest = deleteRequestOf(mapOf("id" to AttributeValue.S("override")))
        }

        callbackCount shouldBeEqualTo 1
        overriddenRequest.deleteRequest.shouldNotBeNull().key["id"] shouldBeEqualTo AttributeValue.S("override")
    }

    @Test
    fun `putItemRequestOf는 빈 item을 허용하지 않는다`() {
        assertFailsWith<IllegalArgumentException> {
            putItemRequestOf(tableName = "test-table", item = emptyMap<String, Any?>())
        }
    }

    @Test
    fun `batchWriteItemRequestOf는 빈 requestItems를 허용하지 않는다`() {
        assertFailsWith<IllegalArgumentException> {
            batchWriteItemRequestOf(emptyMap())
        }
    }
}
