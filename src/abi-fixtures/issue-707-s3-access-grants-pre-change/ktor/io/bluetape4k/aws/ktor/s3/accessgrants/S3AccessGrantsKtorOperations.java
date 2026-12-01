package io.bluetape4k.aws.ktor.s3.accessgrants;

import aws.sdk.kotlin.services.s3control.model.GetDataAccessRequest;
import aws.sdk.kotlin.services.s3control.model.GetDataAccessResponse;
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesRequest;
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesResponse;
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsRequest;
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsResponse;
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsRequest;
import aws.sdk.kotlin.services.s3control.model.ListAccessGrantsResponse;
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsRequest;
import aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsResponse;
import kotlin.coroutines.Continuation;

public interface S3AccessGrantsKtorOperations {

    Object getDataAccess(
        GetDataAccessRequest request,
        Continuation<? super GetDataAccessResponse> continuation
    );

    Object listCallerAccessGrants(
        ListCallerAccessGrantsRequest request,
        Continuation<? super ListCallerAccessGrantsResponse> continuation
    );

    Object listAccessGrants(
        ListAccessGrantsRequest request,
        Continuation<? super ListAccessGrantsResponse> continuation
    );

    Object listAccessGrantsInstances(
        ListAccessGrantsInstancesRequest request,
        Continuation<? super ListAccessGrantsInstancesResponse> continuation
    );

    Object listAccessGrantsLocations(
        ListAccessGrantsLocationsRequest request,
        Continuation<? super ListAccessGrantsLocationsResponse> continuation
    );
}
