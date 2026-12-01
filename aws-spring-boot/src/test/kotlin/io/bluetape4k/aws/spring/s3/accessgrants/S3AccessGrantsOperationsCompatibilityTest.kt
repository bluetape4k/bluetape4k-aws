package io.bluetape4k.aws.spring.s3.accessgrants

import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldContain
import io.bluetape4k.assertions.shouldNotContain
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.s3control.model.CreateAccessGrantRequest

class S3AccessGrantsOperationsCompatibilityTest {

    @Test
    fun `legacy implementation gets payload-free unsupported fallback`() = runTest {
        val request = CreateAccessGrantRequest.builder()
            .accountId("123456789012")
            .build()

        val error = assertFailsWith<UnsupportedOperationException> {
            NoopS3AccessGrantsOperations.createAccessGrant(request)
        }

        error.message shouldContain "createAccessGrant"
        error.message shouldNotContain request.toString()
    }
}
