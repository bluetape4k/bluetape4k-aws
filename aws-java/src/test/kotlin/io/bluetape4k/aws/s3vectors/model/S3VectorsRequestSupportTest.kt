package io.bluetape4k.aws.s3vectors.model

import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldBeEqualTo
import io.bluetape4k.assertions.shouldBeNull
import io.bluetape4k.assertions.shouldHaveSize
import io.bluetape4k.assertions.shouldNotBeNull
import org.junit.jupiter.api.Test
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

class S3VectorsRequestSupportTest {

    @Test
    fun `builder helpers expose all S3 Vectors request models`() {
        val vector = PutInputVector.builder()
            .key("document-1")
            .data(VectorData.fromFloat32(listOf(0.1f, 0.2f)))
            .build()
        val queryVector = VectorData.fromFloat32(listOf(0.1f, 0.2f))
        var callbackCount = 0

        getVectorBucketRequest {
            callbackCount++
        }.vectorBucketName().shouldBeNull()
        callbackCount shouldBeEqualTo 1

        listVectorBucketsRequest {
            prefix("demo")
        }.prefix() shouldBeEqualTo "demo"

        getVectorBucketRequest {
            vectorBucketArn(VECTOR_BUCKET_ARN)
        }.vectorBucketArn() shouldBeEqualTo VECTOR_BUCKET_ARN

        listIndexesRequest {
            vectorBucketArn(VECTOR_BUCKET_ARN)
        }.vectorBucketArn() shouldBeEqualTo VECTOR_BUCKET_ARN

        getIndexRequest {
            indexArn(INDEX_ARN)
        }.indexArn() shouldBeEqualTo INDEX_ARN

        putVectorsRequest {
            indexArn(INDEX_ARN)
            vectors(vector)
        }.vectors() shouldHaveSize 1

        getVectorsRequest {
            indexArn(INDEX_ARN)
            keys("document-1")
        }.keys() shouldHaveSize 1

        listVectorsRequest {
            indexArn(INDEX_ARN)
        }.indexArn() shouldBeEqualTo INDEX_ARN

        queryVectorsRequest {
            indexArn(INDEX_ARN)
            topK(3)
            queryVector(queryVector)
        }.topK() shouldBeEqualTo 3
    }

    @Test
    fun `of helpers apply required fields and invoke callbacks exactly once`() {
        val vector = PutInputVector.builder()
            .key("document-1")
            .data(VectorData.fromFloat32(listOf(0.1f, 0.2f)))
            .build()
        val queryVector = VectorData.fromFloat32(listOf(0.1f, 0.2f))
        var callbackCount = 0

        val listRequest = listVectorBucketsRequestOf(maxResults = 10, nextToken = "token", prefix = "demo") {
            callbackCount++
            maxResults(20)
        }
        listRequest.maxResults() shouldBeEqualTo 20
        listRequest.nextToken() shouldBeEqualTo "token"
        listRequest.prefix() shouldBeEqualTo "demo"
        callbackCount shouldBeEqualTo 1

        getVectorBucketRequestOf("vectors") {
            callbackCount++
            vectorBucketName("vectors-override")
        }.vectorBucketName() shouldBeEqualTo "vectors-override"
        listIndexesRequestOf("vectors") {
            callbackCount++
            prefix("semantic")
        }.prefix() shouldBeEqualTo "semantic"
        getIndexRequestOf("vectors", "semantic") {
            callbackCount++
            indexName("semantic-override")
        }.indexName() shouldBeEqualTo "semantic-override"
        putVectorsRequestOf("vectors", "semantic", listOf(vector)) {
            callbackCount++
            vectors(listOf(vector, vector))
        }.vectors() shouldHaveSize 2
        getVectorsRequestOf("vectors", "semantic", listOf("document-1")) {
            callbackCount++
            keys("document-2")
        }.keys().single() shouldBeEqualTo "document-2"
        listVectorsRequestOf("vectors", "semantic") {
            callbackCount++
            maxResults(10)
        }.maxResults() shouldBeEqualTo 10
        queryVectorsRequestOf("vectors", "semantic", 3, queryVector) {
            callbackCount++
            topK(5)
        }.topK() shouldBeEqualTo 5

        callbackCount shouldBeEqualTo 8
    }

    @Test
    fun `of helpers reject blank or empty required fields`() {
        val vector = PutInputVector.builder()
            .key("document-1")
            .data(VectorData.fromFloat32(listOf(0.1f, 0.2f)))
            .build()
        val queryVector = VectorData.fromFloat32(listOf(0.1f, 0.2f))

        assertFailsWith<IllegalArgumentException> { getVectorBucketRequestOf(" ") }
        assertFailsWith<IllegalArgumentException> { listIndexesRequestOf(" ") }
        assertFailsWith<IllegalArgumentException> { getIndexRequestOf(" ", "semantic") }
        assertFailsWith<IllegalArgumentException> { getIndexRequestOf("vectors", " ") }
        assertFailsWith<IllegalArgumentException> {
            putVectorsRequestOf("vectors", "semantic", emptyList())
        }
        assertFailsWith<IllegalArgumentException> {
            getVectorsRequestOf("vectors", "semantic", emptyList())
        }
        assertFailsWith<IllegalArgumentException> {
            getVectorsRequestOf("vectors", "semantic", listOf(" "))
        }
        assertFailsWith<IllegalArgumentException> { listVectorsRequestOf("vectors", " ") }
        assertFailsWith<IllegalArgumentException> {
            queryVectorsRequestOf("vectors", "semantic", 0, queryVector)
        }

        assertFailsWith<IllegalArgumentException> {
            getVectorBucketRequestOf("vectors") { vectorBucketName(" ") }
        }
        assertFailsWith<IllegalArgumentException> {
            listIndexesRequestOf("vectors") { vectorBucketName(" ") }
        }
        assertFailsWith<IllegalArgumentException> {
            getIndexRequestOf("vectors", "semantic") { indexName(" ") }
        }
        assertFailsWith<IllegalArgumentException> {
            putVectorsRequestOf("vectors", "semantic", listOf(vector)) { vectors(emptyList()) }
        }
        assertFailsWith<IllegalArgumentException> {
            getVectorsRequestOf("vectors", "semantic", listOf("document-1")) { keys(emptyList()) }
        }
        assertFailsWith<IllegalArgumentException> {
            listVectorsRequestOf("vectors", "semantic") { indexName(" ") }
        }
        assertFailsWith<IllegalArgumentException> {
            queryVectorsRequestOf("vectors", "semantic", 3, queryVector) { topK(0) }
        }
        assertFailsWith<IllegalArgumentException> {
            queryVectorsRequestOf("vectors", "semantic", 3, queryVector) { queryVector(null as VectorData?) }
        }
        assertFailsWith<IllegalArgumentException> {
            getVectorBucketRequestOf("vectors") { vectorBucketArn(VECTOR_BUCKET_ARN) }
        }
        assertFailsWith<IllegalArgumentException> {
            getVectorBucketRequestOf("vectors") { vectorBucketArn(" ") }
        }
        assertFailsWith<IllegalArgumentException> {
            listIndexesRequestOf("vectors") { vectorBucketArn(VECTOR_BUCKET_ARN) }
        }
        assertFailsWith<IllegalArgumentException> {
            getIndexRequestOf("vectors", "semantic") { indexArn(INDEX_ARN) }
        }
        assertFailsWith<IllegalArgumentException> {
            getIndexRequestOf("vectors", "semantic") { indexArn(" ") }
        }
        assertFailsWith<IllegalArgumentException> {
            getIndexRequestOf("vectors", "semantic") { indexName(null) }
        }
        assertFailsWith<IllegalArgumentException> {
            putVectorsRequestOf("vectors", "semantic", listOf(vector)) { indexArn(INDEX_ARN) }
        }
        assertFailsWith<IllegalArgumentException> {
            getVectorsRequestOf("vectors", "semantic", listOf("document-1")) { indexArn(INDEX_ARN) }
        }
        assertFailsWith<IllegalArgumentException> {
            listVectorsRequestOf("vectors", "semantic") { indexArn(INDEX_ARN) }
        }
        assertFailsWith<IllegalArgumentException> {
            queryVectorsRequestOf("vectors", "semantic", 3, queryVector) { indexArn(INDEX_ARN) }
        }
    }

    @Test
    fun `query helper preserves the required vector`() {
        val request = queryVectorsRequestOf(
            vectorBucketName = "vectors",
            indexName = "semantic",
            topK = 3,
            queryVector = VectorData.fromFloat32(listOf(0.1f, 0.2f)),
        )

        request.queryVector().shouldNotBeNull()
        request.topK() shouldBeEqualTo 3
    }

    private companion object {
        const val VECTOR_BUCKET_ARN =
            "arn:aws:s3vectors:us-east-1:111122223333:bucket/vectors"
        const val INDEX_ARN =
            "arn:aws:s3vectors:us-east-1:111122223333:bucket/vectors/index/semantic"
    }
}
