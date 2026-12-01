package io.bluetape4k.aws.ktor.s3.accessgrants

import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantRequest
import aws.sdk.kotlin.services.s3control.model.GetDataAccessRequest
import aws.sdk.kotlin.services.s3control.model.GetDataAccessResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsResponse
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsRequest
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsResponse
import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldContain
import io.bluetape4k.assertions.shouldNotContain
import io.bluetape4k.junit5.coroutines.runSuspendIO
import org.junit.jupiter.api.Test

class S3AccessGrantsKtorOperationsCompatibilityTest {

    @Test
    fun `legacy implementation gets payload-free unsupported fallback`() = runSuspendIO {
        val request = CreateAccessGrantRequest { accountId = "123456789012" }

        val error = assertFailsWith<UnsupportedOperationException> {
            LegacyS3AccessGrantsKtorOperations.createAccessGrant(request)
        }

        error.message shouldContain "createAccessGrant"
        error.message shouldNotContain request.toString()
    }

    private object LegacyS3AccessGrantsKtorOperations: S3AccessGrantsKtorOperations {
        override suspend fun getDataAccess(request: GetDataAccessRequest): GetDataAccessResponse =
            throw UnsupportedOperationException("legacy getDataAccess")

        override suspend fun listCallerAccessGrants(
            request: ListCallerAccessGrantsRequest,
        ): ListCallerAccessGrantsResponse = throw UnsupportedOperationException("legacy listCallerAccessGrants")

        override suspend fun listAccessGrants(request: ListAccessGrantsRequest): ListAccessGrantsResponse =
            throw UnsupportedOperationException("legacy listAccessGrants")

        override suspend fun listAccessGrantsInstances(
            request: ListAccessGrantsInstancesRequest,
        ): ListAccessGrantsInstancesResponse = throw UnsupportedOperationException("legacy listAccessGrantsInstances")

        override suspend fun listAccessGrantsLocations(
            request: ListAccessGrantsLocationsRequest,
        ): ListAccessGrantsLocationsResponse = throw UnsupportedOperationException("legacy listAccessGrantsLocations")
    }
}
