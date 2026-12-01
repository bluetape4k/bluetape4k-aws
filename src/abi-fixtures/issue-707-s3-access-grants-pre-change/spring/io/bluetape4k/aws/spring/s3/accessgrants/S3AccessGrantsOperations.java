package io.bluetape4k.aws.spring.s3.accessgrants;

import kotlin.coroutines.Continuation;
import software.amazon.awssdk.services.s3control.model.GetDataAccessRequest;
import software.amazon.awssdk.services.s3control.model.GetDataAccessResponse;
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsInstancesRequest;
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsInstancesResponse;
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsLocationsRequest;
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsLocationsResponse;
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsRequest;
import software.amazon.awssdk.services.s3control.model.ListAccessGrantsResponse;
import software.amazon.awssdk.services.s3control.model.ListCallerAccessGrantsRequest;
import software.amazon.awssdk.services.s3control.model.ListCallerAccessGrantsResponse;

public interface S3AccessGrantsOperations {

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
