package io.bluetape4k.aws.spring.s3.accessgrants.fixture

import kotlinx.coroutines.runBlocking
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantRequest
import java.lang.reflect.InvocationTargetException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext

object LegacyS3AccessGrantsConsumer {

    @JvmStatic
    fun main(args: Array<String>) = runBlocking {
        val legacy = LegacyS3AccessGrantsOperations
        legacy.getDataAccess(software.amazon.awssdk.services.s3control.model.GetDataAccessRequest.builder().build())
        legacy.listCallerAccessGrants(
            software.amazon.awssdk.services.s3control.model.ListCallerAccessGrantsRequest.builder().build()
        )
        legacy.listAccessGrants(software.amazon.awssdk.services.s3control.model.ListAccessGrantsRequest.builder().build())
        legacy.listAccessGrantsInstances(
            software.amazon.awssdk.services.s3control.model.ListAccessGrantsInstancesRequest.builder().build()
        )
        legacy.listAccessGrantsLocations(
            software.amazon.awssdk.services.s3control.model.ListAccessGrantsLocationsRequest.builder().build()
        )

        val request = CreateAccessGrantRequest.builder().accountId("123456789012").build()
        val method = legacy.javaClass.getMethod(
            "createAccessGrant",
            CreateAccessGrantRequest::class.java,
            Continuation::class.java,
        )
        val continuation = object : Continuation<Any?> {
            override val context = EmptyCoroutineContext

            override fun resumeWith(result: Result<Any?>) {
                result.getOrThrow()
            }
        }
        try {
            method.invoke(legacy, request, continuation)
            error("Expected legacy default method to reject createAccessGrant")
        } catch (error: InvocationTargetException) {
            val cause = error.cause
            check(cause is UnsupportedOperationException)
            check(cause.message == "S3 Access Grants operation 'createAccessGrant' is not supported by this implementation.")
            check(request.toString() !in (cause.message ?: ""))
        }

        println("ISSUE-707-LEGACY-COMPATIBLE")
    }
}
