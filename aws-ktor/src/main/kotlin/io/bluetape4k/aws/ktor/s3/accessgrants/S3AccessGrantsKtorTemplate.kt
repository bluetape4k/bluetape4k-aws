package io.bluetape4k.aws.ktor.s3.accessgrants

import aws.sdk.kotlin.services.s3control.S3ControlClient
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
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsResponse
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsRequest
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsResponse
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsRequest
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsResponse
import aws.sdk.kotlin.services.s3control.model.UpdateAccessGrantsLocationRequest
import aws.sdk.kotlin.services.s3control.model.UpdateAccessGrantsLocationResponse

/** AWS Kotlin SDK [S3ControlClient]를 사용하는 기본 [S3AccessGrantsKtorOperations] 구현입니다. */
@Suppress("TooManyFunctions")
class S3AccessGrantsKtorTemplate(
    private val s3ControlClient: S3ControlClient,
): S3AccessGrantsKtorOperations {

    override suspend fun createAccessGrant(request: CreateAccessGrantRequest): CreateAccessGrantResponse =
        s3ControlClient.createAccessGrant(request)

    override suspend fun getAccessGrant(request: GetAccessGrantRequest): GetAccessGrantResponse =
        s3ControlClient.getAccessGrant(request)

    override suspend fun deleteAccessGrant(request: DeleteAccessGrantRequest): DeleteAccessGrantResponse =
        s3ControlClient.deleteAccessGrant(request)

    override suspend fun createAccessGrantsInstance(
        request: CreateAccessGrantsInstanceRequest,
    ): CreateAccessGrantsInstanceResponse = s3ControlClient.createAccessGrantsInstance(request)

    override suspend fun getAccessGrantsInstance(
        request: GetAccessGrantsInstanceRequest,
    ): GetAccessGrantsInstanceResponse = s3ControlClient.getAccessGrantsInstance(request)

    override suspend fun deleteAccessGrantsInstance(
        request: DeleteAccessGrantsInstanceRequest,
    ): DeleteAccessGrantsInstanceResponse = s3ControlClient.deleteAccessGrantsInstance(request)

    override suspend fun createAccessGrantsLocation(
        request: CreateAccessGrantsLocationRequest,
    ): CreateAccessGrantsLocationResponse = s3ControlClient.createAccessGrantsLocation(request)

    override suspend fun getAccessGrantsLocation(
        request: GetAccessGrantsLocationRequest,
    ): GetAccessGrantsLocationResponse = s3ControlClient.getAccessGrantsLocation(request)

    override suspend fun updateAccessGrantsLocation(
        request: UpdateAccessGrantsLocationRequest,
    ): UpdateAccessGrantsLocationResponse = s3ControlClient.updateAccessGrantsLocation(request)

    override suspend fun deleteAccessGrantsLocation(
        request: DeleteAccessGrantsLocationRequest,
    ): DeleteAccessGrantsLocationResponse = s3ControlClient.deleteAccessGrantsLocation(request)

    override suspend fun getDataAccess(request: GetDataAccessRequest): GetDataAccessResponse =
        s3ControlClient.getDataAccess(request)

    override suspend fun listCallerAccessGrants(
        request: ListCallerAccessGrantsRequest,
    ): ListCallerAccessGrantsResponse =
        s3ControlClient.listCallerAccessGrants(request)

    override suspend fun listAccessGrants(request: ListAccessGrantsRequest): ListAccessGrantsResponse =
        s3ControlClient.listAccessGrants(request)

    override suspend fun listAccessGrantsInstances(
        request: ListAccessGrantsInstancesRequest,
    ): ListAccessGrantsInstancesResponse =
        s3ControlClient.listAccessGrantsInstances(request)

    override suspend fun listAccessGrantsLocations(
        request: ListAccessGrantsLocationsRequest,
    ): ListAccessGrantsLocationsResponse =
        s3ControlClient.listAccessGrantsLocations(request)
}
