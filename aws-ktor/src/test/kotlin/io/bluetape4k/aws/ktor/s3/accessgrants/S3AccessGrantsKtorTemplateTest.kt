package io.bluetape4k.aws.ktor.s3.accessgrants

import aws.sdk.kotlin.services.s3control.S3ControlClient
import aws.sdk.kotlin.services.s3control.model.AccessGrantsLocationConfiguration
import aws.sdk.kotlin.services.s3control.model.Credentials
import aws.sdk.kotlin.services.s3control.model.S3ControlException
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantRequest
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantResponse
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantsInstanceRequest
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantsInstanceResponse
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantsLocationRequest
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantsLocationResponse
import aws.sdk.kotlin.services.s3control.model.DeleteAccessGrantRequest
import aws.sdk.kotlin.services.s3control.model.DeleteAccessGrantResponse
import aws.sdk.kotlin.services.s3control.model.DeleteAccessGrantsInstanceRequest
import aws.sdk.kotlin.services.s3control.model.DeleteAccessGrantsInstanceResponse
import aws.sdk.kotlin.services.s3control.model.DeleteAccessGrantsLocationRequest
import aws.sdk.kotlin.services.s3control.model.DeleteAccessGrantsLocationResponse
import aws.sdk.kotlin.services.s3control.model.GetDataAccessRequest
import aws.sdk.kotlin.services.s3control.model.GetDataAccessResponse
import aws.sdk.kotlin.services.s3control.model.GetAccessGrantRequest
import aws.sdk.kotlin.services.s3control.model.GetAccessGrantResponse
import aws.sdk.kotlin.services.s3control.model.GetAccessGrantsInstanceRequest
import aws.sdk.kotlin.services.s3control.model.GetAccessGrantsInstanceResponse
import aws.sdk.kotlin.services.s3control.model.GetAccessGrantsLocationRequest
import aws.sdk.kotlin.services.s3control.model.GetAccessGrantsLocationResponse
import aws.sdk.kotlin.services.s3control.model.Grantee
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantEntry
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsResponse
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsRequest
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsResponse
import aws.sdk.kotlin.services.s3control.model.Permission
import aws.sdk.kotlin.services.s3control.model.UpdateAccessGrantsLocationRequest
import aws.sdk.kotlin.services.s3control.model.UpdateAccessGrantsLocationResponse
import io.bluetape4k.assertions.shouldBeEqualTo
import io.bluetape4k.assertions.shouldBeSameInstanceAs
import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.junit5.coroutines.runSuspendIO
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CancellationException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class S3AccessGrantsKtorTemplateTest {

    private val client = mockk<S3ControlClient>()

    @BeforeEach
    fun resetClient() {
        clearMocks(client)
    }

    @Test
    fun `getDataAccess preserves temporary credentials and nullable response fields`() = runSuspendIO {
        val request = GetDataAccessRequest { accountId = "123456789012"; target = "s3://bucket/key" }
        val response = GetDataAccessResponse {
            credentials = Credentials {
                accessKeyId = "temporary-access-key"
                secretAccessKey = "temporary-secret-key"
                sessionToken = "temporary-session-token"
            }
            matchedGrantTarget = null
        }
        coEvery { client.getDataAccess(request) } returns response

        val result = S3AccessGrantsKtorTemplate(client).getDataAccess(request)

        result shouldBeSameInstanceAs response
        result.credentials?.accessKeyId shouldBeEqualTo "temporary-access-key"
        result.credentials?.secretAccessKey shouldBeEqualTo "temporary-secret-key"
        result.credentials?.sessionToken shouldBeEqualTo "temporary-session-token"
        result.credentials?.expiration shouldBeEqualTo null
        result.matchedGrantTarget shouldBeEqualTo null
        coVerify(exactly = 1) { client.getDataAccess(request) }
    }

    @Test
    fun `listCallerAccessGrants delegates with pagination and preserves response token`() = runSuspendIO {
        val request = ListCallerAccessGrantsRequest {
            accountId = "123456789012"
            nextToken = "request-page"
        }
        val response = ListCallerAccessGrantsResponse { nextToken = "response-page" }
        val captured = slot<ListCallerAccessGrantsRequest>()
        coEvery { client.listCallerAccessGrants(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).listCallerAccessGrants(request)

        captured.captured.nextToken shouldBeEqualTo "request-page"
        result.nextToken shouldBeEqualTo "response-page"
        coVerify(exactly = 1) { client.listCallerAccessGrants(any<ListCallerAccessGrantsRequest>()) }
    }

    @Test
    fun `listAccessGrants preserves pagination and unknown permission values`() = runSuspendIO {
        val request = ListAccessGrantsRequest {
            accountId = "123456789012"
            nextToken = "request-page"
        }
        val unknownPermission = Permission.SdkUnknown("ADMIN")
        val response = ListAccessGrantsResponse {
            nextToken = "response-page"
            accessGrantsList = listOf(ListAccessGrantEntry { permission = unknownPermission })
        }
        val captured = slot<ListAccessGrantsRequest>()
        coEvery { client.listAccessGrants(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).listAccessGrants(request)

        captured.captured.nextToken shouldBeEqualTo "request-page"
        result.nextToken shouldBeEqualTo "response-page"
        result.accessGrantsList?.single()?.permission shouldBeEqualTo unknownPermission
    }

    @Test
    fun `listAccessGrantsInstances preserves nullable values and pagination`() = runSuspendIO {
        val request = ListAccessGrantsInstancesRequest {
            accountId = "123456789012"
            nextToken = "request-page"
        }
        val response = ListAccessGrantsInstancesResponse { nextToken = "response-page" }
        coEvery { client.listAccessGrantsInstances(request) } returns response

        val result = S3AccessGrantsKtorTemplate(client).listAccessGrantsInstances(request)

        result.nextToken shouldBeEqualTo "response-page"
        coVerify(exactly = 1) { client.listAccessGrantsInstances(request) }
    }

    @Test
    fun `listAccessGrantsLocations preserves pagination`() = runSuspendIO {
        val request = ListAccessGrantsLocationsRequest {
            accountId = "123456789012"
            nextToken = "request-page"
        }
        val response = ListAccessGrantsLocationsResponse { nextToken = "response-page" }
        coEvery { client.listAccessGrantsLocations(request) } returns response

        val result = S3AccessGrantsKtorTemplate(client).listAccessGrantsLocations(request)

        result.nextToken shouldBeEqualTo "response-page"
        coVerify(exactly = 1) { client.listAccessGrantsLocations(request) }
    }

    @Test
    fun `createAccessGrant delegates to S3 Control client`() = runSuspendIO {
        val request = CreateAccessGrantRequest { accountId = "123456789012" }
        val response = CreateAccessGrantResponse {}
        val captured = slot<CreateAccessGrantRequest>()
        coEvery { client.createAccessGrant(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).createAccessGrant(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.createAccessGrant(any<CreateAccessGrantRequest>()) }
    }

    @Test
    fun `getAccessGrant delegates to S3 Control client`() = runSuspendIO {
        val request = GetAccessGrantRequest { accountId = "123456789012" }
        val response = GetAccessGrantResponse {}
        val captured = slot<GetAccessGrantRequest>()
        coEvery { client.getAccessGrant(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).getAccessGrant(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.getAccessGrant(any<GetAccessGrantRequest>()) }
    }

    @Test
    fun `deleteAccessGrant delegates to S3 Control client`() = runSuspendIO {
        val request = DeleteAccessGrantRequest { accountId = "123456789012" }
        val response = DeleteAccessGrantResponse {}
        val captured = slot<DeleteAccessGrantRequest>()
        coEvery { client.deleteAccessGrant(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).deleteAccessGrant(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.deleteAccessGrant(any<DeleteAccessGrantRequest>()) }
    }

    @Test
    fun `createAccessGrantsInstance delegates to S3 Control client`() = runSuspendIO {
        val request = CreateAccessGrantsInstanceRequest { accountId = "123456789012" }
        val response = CreateAccessGrantsInstanceResponse {}
        val captured = slot<CreateAccessGrantsInstanceRequest>()
        coEvery { client.createAccessGrantsInstance(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).createAccessGrantsInstance(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.createAccessGrantsInstance(any<CreateAccessGrantsInstanceRequest>()) }
    }

    @Test
    fun `getAccessGrantsInstance delegates to S3 Control client`() = runSuspendIO {
        val request = GetAccessGrantsInstanceRequest { accountId = "123456789012" }
        val response = GetAccessGrantsInstanceResponse {}
        val captured = slot<GetAccessGrantsInstanceRequest>()
        coEvery { client.getAccessGrantsInstance(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).getAccessGrantsInstance(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.getAccessGrantsInstance(any<GetAccessGrantsInstanceRequest>()) }
    }

    @Test
    fun `deleteAccessGrantsInstance delegates to S3 Control client`() = runSuspendIO {
        val request = DeleteAccessGrantsInstanceRequest { accountId = "123456789012" }
        val response = DeleteAccessGrantsInstanceResponse {}
        val captured = slot<DeleteAccessGrantsInstanceRequest>()
        coEvery { client.deleteAccessGrantsInstance(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).deleteAccessGrantsInstance(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.deleteAccessGrantsInstance(any<DeleteAccessGrantsInstanceRequest>()) }
    }

    @Test
    fun `createAccessGrantsLocation delegates to S3 Control client`() = runSuspendIO {
        val request = CreateAccessGrantsLocationRequest { accountId = "123456789012" }
        val response = CreateAccessGrantsLocationResponse {}
        val captured = slot<CreateAccessGrantsLocationRequest>()
        coEvery { client.createAccessGrantsLocation(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).createAccessGrantsLocation(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.createAccessGrantsLocation(any<CreateAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `getAccessGrantsLocation delegates to S3 Control client`() = runSuspendIO {
        val request = GetAccessGrantsLocationRequest { accountId = "123456789012" }
        val response = GetAccessGrantsLocationResponse {}
        val captured = slot<GetAccessGrantsLocationRequest>()
        coEvery { client.getAccessGrantsLocation(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).getAccessGrantsLocation(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.getAccessGrantsLocation(any<GetAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `updateAccessGrantsLocation delegates to S3 Control client`() = runSuspendIO {
        val request = UpdateAccessGrantsLocationRequest { accountId = "123456789012" }
        val response = UpdateAccessGrantsLocationResponse {}
        val captured = slot<UpdateAccessGrantsLocationRequest>()
        coEvery { client.updateAccessGrantsLocation(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).updateAccessGrantsLocation(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.updateAccessGrantsLocation(any<UpdateAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `deleteAccessGrantsLocation delegates to S3 Control client`() = runSuspendIO {
        val request = DeleteAccessGrantsLocationRequest { accountId = "123456789012" }
        val response = DeleteAccessGrantsLocationResponse {}
        val captured = slot<DeleteAccessGrantsLocationRequest>()
        coEvery { client.deleteAccessGrantsLocation(capture(captured)) } returns response

        val result = S3AccessGrantsKtorTemplate(client).deleteAccessGrantsLocation(request)

        result shouldBeSameInstanceAs response
        captured.captured shouldBeSameInstanceAs request
        coVerify(exactly = 1) { client.deleteAccessGrantsLocation(any<DeleteAccessGrantsLocationRequest>()) }
    }

    @Test
    fun `grant management responses preserve nullable fields and unknown permissions`() = runSuspendIO {
        val locationConfiguration = AccessGrantsLocationConfiguration { s3SubPrefix = "reports/" }
        val grantee = Grantee { granteeIdentifier = "user@example.com" }
        val permission = Permission.SdkUnknown("ADMIN")
        val createResponse = CreateAccessGrantResponse {
            accessGrantArn = "arn:aws:s3:us-east-1:123456789012:accessgrant/abc"
            accessGrantId = "grant-1"
            accessGrantsLocationConfiguration = locationConfiguration
            accessGrantsLocationId = "location-1"
            applicationArn = "arn:aws:sso::123456789012:application/app-1"
            grantScope = "reports/*"
            this.grantee = grantee
            this.permission = permission
        }
        val getResponse = GetAccessGrantResponse {
            accessGrantArn = createResponse.accessGrantArn
            accessGrantId = createResponse.accessGrantId
            accessGrantsLocationConfiguration = createResponse.accessGrantsLocationConfiguration
            accessGrantsLocationId = createResponse.accessGrantsLocationId
            applicationArn = createResponse.applicationArn
            grantScope = createResponse.grantScope
            this.grantee = createResponse.grantee
            this.permission = createResponse.permission
        }
        coEvery { client.createAccessGrant(any<CreateAccessGrantRequest>()) } returns createResponse
        coEvery { client.getAccessGrant(any<GetAccessGrantRequest>()) } returns getResponse

        val createResult = S3AccessGrantsKtorTemplate(client).createAccessGrant(CreateAccessGrantRequest {})
        val getResult = S3AccessGrantsKtorTemplate(client).getAccessGrant(GetAccessGrantRequest {})

        createResult.accessGrantArn shouldBeEqualTo createResponse.accessGrantArn
        createResult.accessGrantId shouldBeEqualTo createResponse.accessGrantId
        createResult.accessGrantsLocationConfiguration shouldBeSameInstanceAs locationConfiguration
        createResult.accessGrantsLocationId shouldBeEqualTo "location-1"
        createResult.applicationArn shouldBeEqualTo "arn:aws:sso::123456789012:application/app-1"
        createResult.createdAt shouldBeEqualTo null
        createResult.grantScope shouldBeEqualTo "reports/*"
        createResult.grantee shouldBeSameInstanceAs grantee
        createResult.permission shouldBeEqualTo permission
        getResult shouldBeSameInstanceAs getResponse
        getResult.createdAt shouldBeEqualTo null
    }

    @Test
    @Suppress("DEPRECATION")
    fun `instance management responses preserve nullable fields`() = runSuspendIO {
        val createResponse = CreateAccessGrantsInstanceResponse {
            accessGrantsInstanceArn = "arn:aws:s3:us-east-1:123456789012:access-grants-instance/instance-1"
            accessGrantsInstanceId = "instance-1"
            identityCenterArn = "arn:aws:sso:::instance/ssoins-1"
            identityCenterInstanceArn = "arn:aws:sso:::instance/ssoins-1"
            identityCenterApplicationArn = "arn:aws:sso::123456789012:application/app-1"
        }
        val getResponse = GetAccessGrantsInstanceResponse {
            accessGrantsInstanceArn = createResponse.accessGrantsInstanceArn
            accessGrantsInstanceId = createResponse.accessGrantsInstanceId
            identityCenterArn = createResponse.identityCenterArn
            identityCenterInstanceArn = createResponse.identityCenterInstanceArn
            identityCenterApplicationArn = createResponse.identityCenterApplicationArn
        }
        coEvery { client.createAccessGrantsInstance(any<CreateAccessGrantsInstanceRequest>()) } returns createResponse
        coEvery { client.getAccessGrantsInstance(any<GetAccessGrantsInstanceRequest>()) } returns getResponse

        val createResult = S3AccessGrantsKtorTemplate(client).createAccessGrantsInstance(CreateAccessGrantsInstanceRequest {})
        val getResult = S3AccessGrantsKtorTemplate(client).getAccessGrantsInstance(GetAccessGrantsInstanceRequest {})

        createResult.accessGrantsInstanceArn shouldBeEqualTo createResponse.accessGrantsInstanceArn
        createResult.accessGrantsInstanceId shouldBeEqualTo createResponse.accessGrantsInstanceId
        createResult.createdAt shouldBeEqualTo null
        createResult.identityCenterArn shouldBeEqualTo createResponse.identityCenterArn
        createResult.identityCenterInstanceArn shouldBeEqualTo createResponse.identityCenterInstanceArn
        createResult.identityCenterApplicationArn shouldBeEqualTo createResponse.identityCenterApplicationArn
        getResult shouldBeSameInstanceAs getResponse
        getResult.createdAt shouldBeEqualTo null
    }

    @Test
    fun `location management responses preserve nullable fields`() = runSuspendIO {
        val createResponse = CreateAccessGrantsLocationResponse {
            accessGrantsLocationArn = "arn:aws:s3:us-east-1:123456789012:access-grants-location/location-1"
            accessGrantsLocationId = "location-1"
            iamRoleArn = "arn:aws:iam::123456789012:role/S3AccessGrants"
            locationScope = "s3://bucket/"
        }
        val getResponse = GetAccessGrantsLocationResponse {
            accessGrantsLocationArn = createResponse.accessGrantsLocationArn
            accessGrantsLocationId = createResponse.accessGrantsLocationId
            iamRoleArn = createResponse.iamRoleArn
            locationScope = createResponse.locationScope
        }
        val updateResponse = UpdateAccessGrantsLocationResponse {
            accessGrantsLocationArn = createResponse.accessGrantsLocationArn
            accessGrantsLocationId = createResponse.accessGrantsLocationId
            iamRoleArn = createResponse.iamRoleArn
            locationScope = "s3://bucket/reports/"
        }
        coEvery { client.createAccessGrantsLocation(any<CreateAccessGrantsLocationRequest>()) } returns createResponse
        coEvery { client.getAccessGrantsLocation(any<GetAccessGrantsLocationRequest>()) } returns getResponse
        coEvery { client.updateAccessGrantsLocation(any<UpdateAccessGrantsLocationRequest>()) } returns updateResponse

        val template = S3AccessGrantsKtorTemplate(client)
        val createResult = template.createAccessGrantsLocation(CreateAccessGrantsLocationRequest {})
        val getResult = template.getAccessGrantsLocation(GetAccessGrantsLocationRequest {})
        val updateResult = template.updateAccessGrantsLocation(UpdateAccessGrantsLocationRequest {})

        createResult.accessGrantsLocationArn shouldBeEqualTo createResponse.accessGrantsLocationArn
        createResult.accessGrantsLocationId shouldBeEqualTo "location-1"
        createResult.createdAt shouldBeEqualTo null
        createResult.iamRoleArn shouldBeEqualTo "arn:aws:iam::123456789012:role/S3AccessGrants"
        createResult.locationScope shouldBeEqualTo "s3://bucket/"
        getResult shouldBeSameInstanceAs getResponse
        getResult.createdAt shouldBeEqualTo null
        updateResult shouldBeSameInstanceAs updateResponse
        updateResult.createdAt shouldBeEqualTo null
        updateResult.locationScope shouldBeEqualTo "s3://bucket/reports/"
    }

    @Test
    fun `management call preserves SDK exception identity`() = runSuspendIO {
        val request = CreateAccessGrantRequest { accountId = "123456789012" }
        val failure = S3ControlException("AccessDenied")
        coEvery { client.createAccessGrant(request) } throws failure

        val error = assertFailsWith<S3ControlException> {
            S3AccessGrantsKtorTemplate(client).createAccessGrant(request)
        }

        error shouldBeSameInstanceAs failure
        error.message shouldBeEqualTo "AccessDenied"
        coVerify(exactly = 1) { client.createAccessGrant(request) }
    }

    @Test
    fun `management call preserves cancellation`() = runSuspendIO {
        val request = CreateAccessGrantRequest { accountId = "123456789012" }
        val cancellation = CancellationException("cancelled")
        coEvery { client.createAccessGrant(request) } throws cancellation

        val error = assertFailsWith<CancellationException> {
            S3AccessGrantsKtorTemplate(client).createAccessGrant(request)
        }

        error shouldBeSameInstanceAs cancellation
    }
}
