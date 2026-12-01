package io.bluetape4k.aws.ktor.s3.accessgrants

import aws.sdk.kotlin.services.s3control.model.GetDataAccessRequest
import aws.sdk.kotlin.services.s3control.model.GetDataAccessResponse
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

/**
 * Ktor 애플리케이션을 위한 AWS Kotlin SDK suspend S3 Access Grants 작업입니다.
 *
 * 데이터 접근 자격 증명, 목록 및 선택된 관리 응답을 원본 Kotlin SDK 모델로 반환합니다.
 * 기본 관리 구현은 SDK를 호출하지 않고 payload 없는 `UnsupportedOperationException`을 던지며,
 * template 구현은 native suspend client 호출과 `AccessDenied`, validation exception,
 * cancellation, caller-owned client lifecycle을 그대로 전달합니다. Identity Center 연결,
 * prefix 조회, resource policy, paginator/Flow facade는 이 wrapper 범위가 아니므로 native
 * `S3ControlClient`에서 계속 사용할 수 있습니다.
 */
@Suppress("TooManyFunctions")
interface S3AccessGrantsKtorOperations {

    /** Access Grant가 적용되는 S3 URI의 임시 데이터 접근 자격 증명을 요청합니다. */
    suspend fun getDataAccess(request: GetDataAccessRequest): GetDataAccessResponse

    /** 호출자가 사용할 수 있는 Access Grant 목록을 조회합니다. */
    suspend fun listCallerAccessGrants(request: ListCallerAccessGrantsRequest): ListCallerAccessGrantsResponse

    /** Access Grants 인스턴스의 Grant 목록을 조회합니다. */
    suspend fun listAccessGrants(request: ListAccessGrantsRequest): ListAccessGrantsResponse

    /** 계정의 Access Grants 인스턴스 목록을 조회합니다. */
    suspend fun listAccessGrantsInstances(
        request: ListAccessGrantsInstancesRequest,
    ): ListAccessGrantsInstancesResponse

    /** 등록된 Access Grants 위치 목록을 조회합니다. */
    suspend fun listAccessGrantsLocations(
        request: ListAccessGrantsLocationsRequest,
    ): ListAccessGrantsLocationsResponse

    /** native `CreateAccessGrantRequest`로 Access Grant를 생성하고 response를 반환합니다. */
    suspend fun createAccessGrant(request: CreateAccessGrantRequest): CreateAccessGrantResponse =
        unsupportedManagementOperation("createAccessGrant")

    /** native `GetAccessGrantRequest`로 단일 Access Grant를 조회합니다. */
    suspend fun getAccessGrant(request: GetAccessGrantRequest): GetAccessGrantResponse =
        unsupportedManagementOperation("getAccessGrant")

    /** native `DeleteAccessGrantRequest`로 Access Grant를 삭제합니다. */
    suspend fun deleteAccessGrant(request: DeleteAccessGrantRequest): DeleteAccessGrantResponse =
        unsupportedManagementOperation("deleteAccessGrant")

    /** native `CreateAccessGrantsInstanceRequest`로 Access Grants instance를 생성합니다. */
    suspend fun createAccessGrantsInstance(
        request: CreateAccessGrantsInstanceRequest,
    ): CreateAccessGrantsInstanceResponse = unsupportedManagementOperation("createAccessGrantsInstance")

    /** native `GetAccessGrantsInstanceRequest`로 Access Grants instance를 조회합니다. */
    suspend fun getAccessGrantsInstance(
        request: GetAccessGrantsInstanceRequest,
    ): GetAccessGrantsInstanceResponse = unsupportedManagementOperation("getAccessGrantsInstance")

    /** native `DeleteAccessGrantsInstanceRequest`로 Access Grants instance를 삭제합니다. */
    suspend fun deleteAccessGrantsInstance(
        request: DeleteAccessGrantsInstanceRequest,
    ): DeleteAccessGrantsInstanceResponse = unsupportedManagementOperation("deleteAccessGrantsInstance")

    /** native `CreateAccessGrantsLocationRequest`로 Access Grants location을 생성합니다. */
    suspend fun createAccessGrantsLocation(
        request: CreateAccessGrantsLocationRequest,
    ): CreateAccessGrantsLocationResponse = unsupportedManagementOperation("createAccessGrantsLocation")

    /** native `GetAccessGrantsLocationRequest`로 Access Grants location을 조회합니다. */
    suspend fun getAccessGrantsLocation(
        request: GetAccessGrantsLocationRequest,
    ): GetAccessGrantsLocationResponse = unsupportedManagementOperation("getAccessGrantsLocation")

    /** native `UpdateAccessGrantsLocationRequest`로 Access Grants location을 갱신합니다. */
    suspend fun updateAccessGrantsLocation(
        request: UpdateAccessGrantsLocationRequest,
    ): UpdateAccessGrantsLocationResponse = unsupportedManagementOperation("updateAccessGrantsLocation")

    /** native `DeleteAccessGrantsLocationRequest`로 Access Grants location을 삭제합니다. */
    suspend fun deleteAccessGrantsLocation(
        request: DeleteAccessGrantsLocationRequest,
    ): DeleteAccessGrantsLocationResponse = unsupportedManagementOperation("deleteAccessGrantsLocation")

    private fun unsupportedManagementOperation(operation: String): Nothing =
        throw UnsupportedOperationException(
            "S3 Access Grants operation '$operation' is not supported by this implementation.",
        )
}
