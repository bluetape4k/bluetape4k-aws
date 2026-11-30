package io.bluetape4k.aws.s3.model

import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldBeEqualTo
import org.junit.jupiter.api.Test

@Suppress("DEPRECATION")
class CopyObjectRequestSupportTest {

    private companion object {
        const val SOURCE_BUCKET = "source-bucket"
        const val SOURCE_KEY = "docs/source.txt"
        const val DESTINATION_BUCKET = "destination-bucket"
        const val DESTINATION_KEY = "archive/source.txt"
    }

    @Test
    fun `builder-only helper applies sdk fields`() {
        val request = copyObjectRequest {
            sourceBucket(SOURCE_BUCKET)
            sourceKey(SOURCE_KEY)
            destinationBucket(DESTINATION_BUCKET)
            destinationKey(DESTINATION_KEY)
            metadataDirective("REPLACE")
        }

        request.sourceBucket() shouldBeEqualTo SOURCE_BUCKET
        request.sourceKey() shouldBeEqualTo SOURCE_KEY
        request.destinationBucket() shouldBeEqualTo DESTINATION_BUCKET
        request.destinationKey() shouldBeEqualTo DESTINATION_KEY
        request.metadataDirectiveAsString() shouldBeEqualTo "REPLACE"
    }

    @Test
    fun `of helper applies required fields before callback and invokes callback once`() {
        var callbackCount = 0
        val request = copyObjectRequestOf(
            SOURCE_BUCKET,
            SOURCE_KEY,
            DESTINATION_BUCKET,
            DESTINATION_KEY,
        ) {
            callbackCount++
            destinationKey("archive/override.txt")
            metadataDirective("REPLACE")
        }

        callbackCount shouldBeEqualTo 1
        request.sourceBucket() shouldBeEqualTo SOURCE_BUCKET
        request.sourceKey() shouldBeEqualTo SOURCE_KEY
        request.destinationBucket() shouldBeEqualTo DESTINATION_BUCKET
        request.destinationKey() shouldBeEqualTo "archive/override.txt"
        request.metadataDirectiveAsString() shouldBeEqualTo "REPLACE"
    }

    @Test
    fun `builder-only helper permits copy source alternate path`() {
        val request = copyObjectRequest {
            copySource("source-bucket/docs/source.txt")
            destinationBucket(DESTINATION_BUCKET)
            destinationKey(DESTINATION_KEY)
        }

        request.copySource() shouldBeEqualTo "source-bucket/docs/source.txt"
        request.sourceBucket() shouldBeEqualTo null
        request.sourceKey() shouldBeEqualTo null
    }

    @Test
    fun `of helper rejects blank required fields`() {
        assertFailsWith<IllegalArgumentException> {
            copyObjectRequestOf(" ", SOURCE_KEY, DESTINATION_BUCKET, DESTINATION_KEY)
        }
        assertFailsWith<IllegalArgumentException> {
            copyObjectRequestOf(SOURCE_BUCKET, " ", DESTINATION_BUCKET, DESTINATION_KEY)
        }
        assertFailsWith<IllegalArgumentException> {
            copyObjectRequestOf(SOURCE_BUCKET, SOURCE_KEY, " ", DESTINATION_KEY)
        }
        assertFailsWith<IllegalArgumentException> {
            copyObjectRequestOf(SOURCE_BUCKET, SOURCE_KEY, DESTINATION_BUCKET, " ")
        }
        assertFailsWith<IllegalArgumentException> {
            copyObjectRequestOf(SOURCE_BUCKET, SOURCE_KEY, DESTINATION_BUCKET, DESTINATION_KEY) {
                sourceBucket(" ")
            }
        }
        assertFailsWith<IllegalArgumentException> {
            copyObjectRequestOf(SOURCE_BUCKET, SOURCE_KEY, DESTINATION_BUCKET, DESTINATION_KEY) {
                destinationKey(" ")
            }
        }
    }
}
