package io.bluetape4k.aws.s3.model

import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldBeEqualTo
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.s3.model.ObjectIdentifier

class DeleteObjectRequestSupportTest {

    private companion object {
        const val BUCKET = "demo-bucket"
        const val REQUESTER = "requester"
        const val EXPECTED_BUCKET_OWNER = "123456789012"
        val IDENTIFIERS = listOf(
            objectIdentifier("logs/app.log"),
            objectIdentifier("logs/worker.log"),
        )
    }

    @Test
    fun `identifiers helper preserves bucket, identifiers, and request payer`() {
        val request = deleteObjectsRequestOf(BUCKET, IDENTIFIERS, REQUESTER)

        request.bucket() shouldBeEqualTo BUCKET
        request.delete().objects() shouldBeEqualTo IDENTIFIERS
        request.delete().quiet() shouldBeEqualTo false
        request.requestPayerAsString() shouldBeEqualTo REQUESTER
    }

    @Test
    fun `identifiers helper applies builder fields after helper defaults`() {
        var callbackCount = 0
        val request = deleteObjectsRequestOf(BUCKET, IDENTIFIERS, REQUESTER) {
            callbackCount++
            requestPayer("builder-requester")
            bypassGovernanceRetention(true)
            expectedBucketOwner(EXPECTED_BUCKET_OWNER)
        }

        callbackCount shouldBeEqualTo 1
        request.requestPayerAsString() shouldBeEqualTo "builder-requester"
        request.bypassGovernanceRetention() shouldBeEqualTo true
        request.expectedBucketOwner() shouldBeEqualTo EXPECTED_BUCKET_OWNER
    }

    @Test
    fun `identifiers builder path permits omitted request payer`() {
        val request = deleteObjectsRequestOf(BUCKET, IDENTIFIERS) {
            expectedBucketOwner(EXPECTED_BUCKET_OWNER)
        }

        request.requestPayerAsString() shouldBeEqualTo null
        request.expectedBucketOwner() shouldBeEqualTo EXPECTED_BUCKET_OWNER
    }

    @Test
    fun `identifiers helper rejects blank bucket and empty identifiers`() {
        assertFailsWith<IllegalArgumentException> {
            deleteObjectsRequestOf(" ", IDENTIFIERS)
        }
        assertFailsWith<IllegalArgumentException> {
            deleteObjectsRequestOf(BUCKET, emptyList<ObjectIdentifier>())
        }
        assertFailsWith<IllegalArgumentException> {
            deleteObjectsRequestOf(BUCKET, emptyList<ObjectIdentifier>()) {
                expectedBucketOwner(EXPECTED_BUCKET_OWNER)
            }
        }
    }
}
