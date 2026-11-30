package io.bluetape4k.aws.s3

import io.bluetape4k.assertions.shouldBeEqualTo
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.s3.S3AsyncClient
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.CopyObjectRequest
import software.amazon.awssdk.services.s3.model.CopyObjectResponse
import software.amazon.awssdk.services.s3.model.CopyObjectResult
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse
import java.util.concurrent.CompletableFuture
import java.util.function.Consumer

class S3MoveObjectRequestTest {

    private companion object {
        const val SOURCE_BUCKET = "source-bucket"
        const val SOURCE_KEY = "docs/source.txt"
        const val DESTINATION_BUCKET = "destination-bucket"
        const val DESTINATION_KEY = "archive/source.txt"
    }

    @Test
    fun `sync scalar move sends reusable copy request`() {
        val client = mockk<S3Client>()
        val request = slot<CopyObjectRequest>()
        val deleteRequest = slot<Consumer<DeleteObjectRequest.Builder>>()
        every { client.copyObject(capture(request)) } returns copyResponse()
        every { client.deleteObject(capture(deleteRequest)) } returns deleteResponse()

        client.moveObject(SOURCE_BUCKET, SOURCE_KEY, DESTINATION_BUCKET, DESTINATION_KEY)

        request.captured.sourceBucket() shouldBeEqualTo SOURCE_BUCKET
        request.captured.sourceKey() shouldBeEqualTo SOURCE_KEY
        request.captured.destinationBucket() shouldBeEqualTo DESTINATION_BUCKET
        request.captured.destinationKey() shouldBeEqualTo DESTINATION_KEY
        val deleteBuilder = DeleteObjectRequest.builder()
        deleteRequest.captured.accept(deleteBuilder)
        val deleteRequestValue = deleteBuilder.build()
        deleteRequestValue.bucket() shouldBeEqualTo SOURCE_BUCKET
        deleteRequestValue.key() shouldBeEqualTo SOURCE_KEY
        verify(exactly = 1) { client.copyObject(any<CopyObjectRequest>()) }
        verify(exactly = 1) { client.deleteObject(any<Consumer<DeleteObjectRequest.Builder>>()) }
    }

    @Test
    fun `async scalar move sends reusable copy request`() {
        val client = mockk<S3AsyncClient>()
        val request = slot<CopyObjectRequest>()
        every { client.copyObject(capture(request)) } returns CompletableFuture.completedFuture(copyResponse())
        every {
            client.deleteObject(any<Consumer<DeleteObjectRequest.Builder>>())
        } returns CompletableFuture.completedFuture(deleteResponse())

        client.moveObjectAsync(SOURCE_BUCKET, SOURCE_KEY, DESTINATION_BUCKET, DESTINATION_KEY).join()

        request.captured.sourceBucket() shouldBeEqualTo SOURCE_BUCKET
        request.captured.sourceKey() shouldBeEqualTo SOURCE_KEY
        request.captured.destinationBucket() shouldBeEqualTo DESTINATION_BUCKET
        request.captured.destinationKey() shouldBeEqualTo DESTINATION_KEY
        verify(exactly = 1) { client.copyObject(any<CopyObjectRequest>()) }
    }

    @Test
    fun `coroutine builder move preserves callback request fields`() = runTest {
        val client = mockk<S3AsyncClient>()
        val request = slot<CopyObjectRequest>()
        every { client.copyObject(capture(request)) } returns CompletableFuture.completedFuture(copyResponse())
        every { client.deleteObject(any<DeleteObjectRequest>()) } returns CompletableFuture.completedFuture(deleteResponse())

        client.moveObject(
            copyObjectRequest = {
                sourceBucket(SOURCE_BUCKET)
                sourceKey(SOURCE_KEY)
                destinationBucket(DESTINATION_BUCKET)
                destinationKey(DESTINATION_KEY)
            },
            deleteObjectRequest = {
                bucket(SOURCE_BUCKET)
                key(SOURCE_KEY)
            },
        )

        request.captured.sourceBucket() shouldBeEqualTo SOURCE_BUCKET
        request.captured.sourceKey() shouldBeEqualTo SOURCE_KEY
        request.captured.destinationBucket() shouldBeEqualTo DESTINATION_BUCKET
        request.captured.destinationKey() shouldBeEqualTo DESTINATION_KEY
        verify(exactly = 1) { client.copyObject(any<CopyObjectRequest>()) }
    }

    private fun copyResponse(): CopyObjectResponse =
        CopyObjectResponse.builder()
            .copyObjectResult(CopyObjectResult.builder().eTag("etag").build())
            .build()

    private fun deleteResponse(): DeleteObjectResponse = DeleteObjectResponse.builder().build()
}
