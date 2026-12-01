package io.bluetape4k.aws.ktor.s3.accessgrants.fixture

import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantRequest
import aws.sdk.kotlin.services.s3control.model.GetDataAccessRequest
import java.lang.reflect.InvocationTargetException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.runBlocking

object LegacyS3AccessGrantsKtorConsumer {

    @JvmStatic
    fun main(args: Array<String>) = runBlocking {
        val legacy = LegacyS3AccessGrantsKtorOperations
        legacy.getDataAccess(GetDataAccessRequest {})
        legacy.listCallerAccessGrants(aws.sdk.kotlin.services.s3control.model.ListCallerAccessGrantsRequest {})
        legacy.listAccessGrants(aws.sdk.kotlin.services.s3control.model.ListAccessGrantsRequest {})
        legacy.listAccessGrantsInstances(aws.sdk.kotlin.services.s3control.model.ListAccessGrantsInstancesRequest {})
        legacy.listAccessGrantsLocations(aws.sdk.kotlin.services.s3control.model.ListAccessGrantsLocationsRequest {})

        val request = CreateAccessGrantRequest { accountId = "123456789012" }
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
