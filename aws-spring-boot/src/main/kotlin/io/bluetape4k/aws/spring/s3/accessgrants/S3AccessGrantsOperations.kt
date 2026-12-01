package io.bluetape4k.aws.spring.s3.accessgrants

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

/**
 * Spring 애플리케이션을 위한 코루틴 기반 S3 Access Grants 작업입니다.
 *
 * ## 계약
 *
 * 이 인터페이스는 애플리케이션 코드에 `CompletableFuture`를 노출하지 않고 AWS SDK v2
 * S3 Control 클라이언트의 공통 읽기, 데이터 접근 및 선택된 관리 요청 경로를 제공합니다.
 * 모든 메서드는 AWS SDK native request/response 모델을 그대로 사용하며, 이 인터페이스의
 * 기본 관리 구현은 SDK를 호출하지 않고 payload 없는 `UnsupportedOperationException`을 던집니다.
 * `AccessDenied`, validation exception, cancellation과 caller-owned client lifecycle은 원본 SDK
 * 경계를 그대로 따릅니다. Identity Center 연결, prefix 조회, resource policy, paginator/Flow
 * facade는 이 wrapper 범위가 아니며 원본 `S3ControlClient`와 `S3ControlAsyncClient` Bean에서 사용합니다.
 */
@Suppress("TooManyFunctions")
interface S3AccessGrantsOperations {

    /**
     * Access Grant가 적용되는 S3 URI의 임시 데이터 접근 자격 증명을 요청합니다.
     */
    suspend fun getDataAccess(request: GetDataAccessRequest): GetDataAccessResponse

    /**
     * 호출자가 사용할 수 있는 Access Grant 목록을 조회합니다.
     */
    suspend fun listCallerAccessGrants(request: ListCallerAccessGrantsRequest): ListCallerAccessGrantsResponse

    /**
     * Access Grants 인스턴스의 Grant 목록을 조회합니다.
     */
    suspend fun listAccessGrants(request: ListAccessGrantsRequest): ListAccessGrantsResponse

    /**
     * 계정의 Access Grants 인스턴스 목록을 조회합니다.
     */
    suspend fun listAccessGrantsInstances(
        request: ListAccessGrantsInstancesRequest,
    ): ListAccessGrantsInstancesResponse

    /**
     * 등록된 Access Grants 위치 목록을 조회합니다.
     */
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
