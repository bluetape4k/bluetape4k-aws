package io.bluetape4k.aws.spring.s3.accessgrants

import io.bluetape4k.logging.KLogging
import kotlinx.coroutines.future.await
import software.amazon.awssdk.services.s3control.S3ControlAsyncClient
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
import software.amazon.awssdk.services.s3control.model.GetDataAccessRequest
import software.amazon.awssdk.services.s3control.model.GetDataAccessResponse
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

/**
 * AWS SDK v2 [S3ControlAsyncClient]를 사용하는 코루틴 친화적인 [S3AccessGrantsOperations]입니다.
 */
@Suppress("TooManyFunctions")
class S3AccessGrantsCoroutinesTemplate(
    private val s3ControlAsyncClient: S3ControlAsyncClient,
): S3AccessGrantsOperations {

    companion object: KLogging()

    override suspend fun getDataAccess(request: GetDataAccessRequest): GetDataAccessResponse =
        s3ControlAsyncClient.getDataAccess(request).await()

    override suspend fun listCallerAccessGrants(
        request: ListCallerAccessGrantsRequest,
    ): ListCallerAccessGrantsResponse =
        s3ControlAsyncClient.listCallerAccessGrants(request).await()

    override suspend fun listAccessGrants(request: ListAccessGrantsRequest): ListAccessGrantsResponse =
        s3ControlAsyncClient.listAccessGrants(request).await()

    override suspend fun listAccessGrantsInstances(
        request: ListAccessGrantsInstancesRequest,
    ): ListAccessGrantsInstancesResponse =
        s3ControlAsyncClient.listAccessGrantsInstances(request).await()

    override suspend fun listAccessGrantsLocations(
        request: ListAccessGrantsLocationsRequest,
    ): ListAccessGrantsLocationsResponse =
        s3ControlAsyncClient.listAccessGrantsLocations(request).await()

    override suspend fun createAccessGrant(request: CreateAccessGrantRequest): CreateAccessGrantResponse =
        s3ControlAsyncClient.createAccessGrant(request).await()

    override suspend fun getAccessGrant(request: GetAccessGrantRequest): GetAccessGrantResponse =
        s3ControlAsyncClient.getAccessGrant(request).await()

    override suspend fun deleteAccessGrant(request: DeleteAccessGrantRequest): DeleteAccessGrantResponse =
        s3ControlAsyncClient.deleteAccessGrant(request).await()

    override suspend fun createAccessGrantsInstance(
        request: CreateAccessGrantsInstanceRequest,
    ): CreateAccessGrantsInstanceResponse = s3ControlAsyncClient.createAccessGrantsInstance(request).await()

    override suspend fun getAccessGrantsInstance(
        request: GetAccessGrantsInstanceRequest,
    ): GetAccessGrantsInstanceResponse = s3ControlAsyncClient.getAccessGrantsInstance(request).await()

    override suspend fun deleteAccessGrantsInstance(
        request: DeleteAccessGrantsInstanceRequest,
    ): DeleteAccessGrantsInstanceResponse = s3ControlAsyncClient.deleteAccessGrantsInstance(request).await()

    override suspend fun createAccessGrantsLocation(
        request: CreateAccessGrantsLocationRequest,
    ): CreateAccessGrantsLocationResponse = s3ControlAsyncClient.createAccessGrantsLocation(request).await()

    override suspend fun getAccessGrantsLocation(
        request: GetAccessGrantsLocationRequest,
    ): GetAccessGrantsLocationResponse = s3ControlAsyncClient.getAccessGrantsLocation(request).await()

    override suspend fun updateAccessGrantsLocation(
        request: UpdateAccessGrantsLocationRequest,
    ): UpdateAccessGrantsLocationResponse = s3ControlAsyncClient.updateAccessGrantsLocation(request).await()

    override suspend fun deleteAccessGrantsLocation(
        request: DeleteAccessGrantsLocationRequest,
    ): DeleteAccessGrantsLocationResponse = s3ControlAsyncClient.deleteAccessGrantsLocation(request).await()
}
