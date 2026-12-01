package io.bluetape4k.aws.spring.s3.accessgrants

import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldBeEqualTo
import io.bluetape4k.assertions.shouldBeSameInstanceAs
import io.bluetape4k.assertions.shouldNotContain
import io.bluetape4k.aws.spring.s3.AbstractS3Test
import io.bluetape4k.concurrent.completableFutureOf
import io.bluetape4k.logging.KLogging
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.s3control.S3ControlAsyncClient
import software.amazon.awssdk.services.s3control.model.S3ControlException
import software.amazon.awssdk.services.s3control.model.GetDataAccessRequest
import software.amazon.awssdk.services.s3control.model.GetDataAccessResponse
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantRequest
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantResponse
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantsInstanceRequest
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantsInstanceResponse
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantsLocationRequest
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantsLocationResponse
import software.amazon.awssdk.services.s3control.model.DeleteAccessGrantRequest
import software.amazon.awssdk.services.s3control.model.DeleteAccessGrantResponse
import software.amazon.awssdk.services.s3control.model.DeleteAccessGrantsInstanceRequest
import software.amazon.awssdk.services.s3control.model.DeleteAccessGrantsInstanceResponse
import software.amazon.awssdk.services.s3control.model.DeleteAccessGrantsLocationRequest
import software.amazon.awssdk.services.s3control.model.DeleteAccessGrantsLocationResponse
import software.amazon.awssdk.services.s3control.model.GetAccessGrantRequest
import software.amazon.awssdk.services.s3control.model.GetAccessGrantResponse
import software.amazon.awssdk.services.s3control.model.GetAccessGrantsInstanceRequest
import software.amazon.awssdk.services.s3control.model.GetAccessGrantsInstanceResponse
import software.amazon.awssdk.services.s3control.model.GetAccessGrantsLocationRequest
import software.amazon.awssdk.services.s3control.model.GetAccessGrantsLocationResponse
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsInstancesRequest
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsInstancesResponse
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsLocationsRequest
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsLocationsResponse
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsRequest
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsResponse
import software.amazon.awssdk.services.s3control.model.ListCallerAccessGrantsRequest
import software.amazon.awssdk.services.s3control.model.ListCallerAccessGrantsResponse
import software.amazon.awssdk.services.s3control.model.UpdateAccessGrantsLocationRequest
import software.amazon.awssdk.services.s3control.model.UpdateAccessGrantsLocationResponse
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CancellationException

class S3AccessGrantsCoroutinesTemplateTest: AbstractS3Test() {

    companion object: KLogging()

    private val client = mockk<S3ControlAsyncClient>()
    private val template = S3AccessGrantsCoroutinesTemplate(client)

    @BeforeEach
    fun beforeEach() {
        clearMocks(client)
    }

    @Test
    fun `getDataAccess delegates to S3 Control async client`() = runTest {
        val request = GetDataAccessRequest.builder().build()
        val response = GetDataAccessResponse.builder().build()
        every {
            client.getDataAccess(request)
        } returns completableFutureOf(response)

        template.getDataAccess(request) shouldBeSameInstanceAs response

        verify(exactly = 1) { client.getDataAccess(request) }
    }

    @Test
    fun `listCallerAccessGrants delegates to S3 Control async client`() = runTest {
        val request = ListCallerAccessGrantsRequest.builder().build()
        val response = ListCallerAccessGrantsResponse.builder().build()
        every {
            client.listCallerAccessGrants(request)
        } returns completableFutureOf(response)

        template.listCallerAccessGrants(request) shouldBeSameInstanceAs response

        verify(exactly = 1) { client.listCallerAccessGrants(request) }
    }

    @Test
    fun `listAccessGrants delegates to S3 Control async client`() = runTest {
        val request = ListAccessGrantsRequest.builder().build()
        val response = ListAccessGrantsResponse.builder().build()
        every {
            client.listAccessGrants(request)
        } returns completableFutureOf(response)

        template.listAccessGrants(request) shouldBeSameInstanceAs response

        verify(exactly = 1) { client.listAccessGrants(request) }
    }

    @Test
    fun `listAccessGrantsInstances delegates to S3 Control async client`() = runTest {
        val request = ListAccessGrantsInstancesRequest.builder().build()
        val response = ListAccessGrantsInstancesResponse.builder().build()
        every {
            client.listAccessGrantsInstances(request)
        } returns completableFutureOf(response)

        template.listAccessGrantsInstances(request) shouldBeSameInstanceAs response

        verify(exactly = 1) { client.listAccessGrantsInstances(request) }
    }

    @Test
    fun `listAccessGrantsLocations delegates to S3 Control async client`() = runTest {
        val request = ListAccessGrantsLocationsRequest.builder().build()
        val response = ListAccessGrantsLocationsResponse.builder().build()
        every {
            client.listAccessGrantsLocations(request)
        } returns completableFutureOf(response)

        template.listAccessGrantsLocations(request) shouldBeSameInstanceAs response

        verify(exactly = 1) { client.listAccessGrantsLocations(request) }
    }

    @Test
    fun `createAccessGrant delegates to S3 Control async client`() = runTest {
        val request = CreateAccessGrantRequest.builder().build()
        val response = CreateAccessGrantResponse.builder().build()
        val captured = slot<CreateAccessGrantRequest>()
        every { client.createAccessGrant(capture(captured)) } returns completableFutureOf(response)

        template.createAccessGrant(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.createAccessGrant(any<CreateAccessGrantRequest>()) }
    }

    @Test
    fun `getAccessGrant delegates to S3 Control async client`() = runTest {
        val request = GetAccessGrantRequest.builder().build()
        val response = GetAccessGrantResponse.builder().build()
        val captured = slot<GetAccessGrantRequest>()
        every { client.getAccessGrant(capture(captured)) } returns completableFutureOf(response)

        template.getAccessGrant(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.getAccessGrant(any<GetAccessGrantRequest>()) }
    }

    @Test
    fun `deleteAccessGrant delegates to S3 Control async client`() = runTest {
        val request = DeleteAccessGrantRequest.builder().build()
        val response = DeleteAccessGrantResponse.builder().build()
        val captured = slot<DeleteAccessGrantRequest>()
        every { client.deleteAccessGrant(capture(captured)) } returns completableFutureOf(response)

        template.deleteAccessGrant(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.deleteAccessGrant(any<DeleteAccessGrantRequest>()) }
    }

    @Test
    fun `createAccessGrantsInstance delegates to S3 Control async client`() = runTest {
        val request = CreateAccessGrantsInstanceRequest.builder().build()
        val response = CreateAccessGrantsInstanceResponse.builder().build()
        val captured = slot<CreateAccessGrantsInstanceRequest>()
        every { client.createAccessGrantsInstance(capture(captured)) } returns completableFutureOf(response)

        template.createAccessGrantsInstance(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.createAccessGrantsInstance(any<CreateAccessGrantsInstanceRequest>()) }
    }

    @Test
    fun `getAccessGrantsInstance delegates to S3 Control async client`() = runTest {
        val request = GetAccessGrantsInstanceRequest.builder().build()
        val response = GetAccessGrantsInstanceResponse.builder().build()
        val captured = slot<GetAccessGrantsInstanceRequest>()
        every { client.getAccessGrantsInstance(capture(captured)) } returns completableFutureOf(response)

        template.getAccessGrantsInstance(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.getAccessGrantsInstance(any<GetAccessGrantsInstanceRequest>()) }
    }

    @Test
    fun `deleteAccessGrantsInstance delegates to S3 Control async client`() = runTest {
        val request = DeleteAccessGrantsInstanceRequest.builder().build()
        val response = DeleteAccessGrantsInstanceResponse.builder().build()
        val captured = slot<DeleteAccessGrantsInstanceRequest>()
        every { client.deleteAccessGrantsInstance(capture(captured)) } returns completableFutureOf(response)

        template.deleteAccessGrantsInstance(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.deleteAccessGrantsInstance(any<DeleteAccessGrantsInstanceRequest>()) }
    }

    @Test
    fun `createAccessGrantsLocation delegates to S3 Control async client`() = runTest {
        val request = CreateAccessGrantsLocationRequest.builder().build()
        val response = CreateAccessGrantsLocationResponse.builder().build()
        val captured = slot<CreateAccessGrantsLocationRequest>()
        every { client.createAccessGrantsLocation(capture(captured)) } returns completableFutureOf(response)

        template.createAccessGrantsLocation(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.createAccessGrantsLocation(any<CreateAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `getAccessGrantsLocation delegates to S3 Control async client`() = runTest {
        val request = GetAccessGrantsLocationRequest.builder().build()
        val response = GetAccessGrantsLocationResponse.builder().build()
        val captured = slot<GetAccessGrantsLocationRequest>()
        every { client.getAccessGrantsLocation(capture(captured)) } returns completableFutureOf(response)

        template.getAccessGrantsLocation(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.getAccessGrantsLocation(any<GetAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `updateAccessGrantsLocation delegates to S3 Control async client`() = runTest {
        val request = UpdateAccessGrantsLocationRequest.builder().build()
        val response = UpdateAccessGrantsLocationResponse.builder().build()
        val captured = slot<UpdateAccessGrantsLocationRequest>()
        every { client.updateAccessGrantsLocation(capture(captured)) } returns completableFutureOf(response)

        template.updateAccessGrantsLocation(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.updateAccessGrantsLocation(any<UpdateAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `deleteAccessGrantsLocation delegates to S3 Control async client`() = runTest {
        val request = DeleteAccessGrantsLocationRequest.builder().build()
        val response = DeleteAccessGrantsLocationResponse.builder().build()
        val captured = slot<DeleteAccessGrantsLocationRequest>()
        every { client.deleteAccessGrantsLocation(capture(captured)) } returns completableFutureOf(response)

        template.deleteAccessGrantsLocation(request) shouldBeSameInstanceAs response

        captured.captured shouldBeSameInstanceAs request
        verify(exactly = 1) { client.deleteAccessGrantsLocation(any<DeleteAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `createAccessGrant preserves SDK exception identity`() = runTest {
        val request = CreateAccessGrantRequest.builder().build()
        val error = S3ControlException.builder()
            .statusCode(403)
            .message("AccessDenied")
            .build()
        every { client.createAccessGrant(request) } returns CompletableFuture.failedFuture(error)

        val thrown = assertFailsWith<S3ControlException> {
            template.createAccessGrant(request)
        }

        thrown shouldBeSameInstanceAs error
        thrown.message shouldBeEqualTo "AccessDenied"
        thrown.message shouldNotContain request.toString()
        verify(exactly = 1) { client.createAccessGrant(request) }
        verify(exactly = 0) { client.close() }
    }

    @Test
    fun `createAccessGrant preserves cancelled future cancellation`() = runTest {
        val request = CreateAccessGrantRequest.builder().build()
        val future = CompletableFuture<CreateAccessGrantResponse>()
        every { client.createAccessGrant(request) } returns future
        future.cancel(false)

        assertFailsWith<CancellationException> {
            template.createAccessGrant(request)
        }

        verify(exactly = 1) { client.createAccessGrant(request) }
        verify(exactly = 0) { client.close() }
    }
}
