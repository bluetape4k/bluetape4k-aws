package io.bluetape4k.aws.ktor.s3.accessgrants

import aws.sdk.kotlin.services.s3control.S3ControlClient
import io.bluetape4k.assertions.assertFailsWith
import io.bluetape4k.assertions.shouldBeEqualTo
import io.bluetape4k.assertions.shouldBeNull
import io.bluetape4k.assertions.shouldBeSameInstanceAs
import io.bluetape4k.assertions.shouldContain
import io.bluetape4k.assertions.shouldNotBeNull
import io.bluetape4k.assertions.shouldNotContain
import io.bluetape4k.aws.ktor.AwsKtorCore
import io.bluetape4k.aws.ktor.AwsKtorDefaults
import io.bluetape4k.aws.ktor.AwsKtorS3ControlClientCustomizer
import io.bluetape4k.junit5.coroutines.runSuspendIO
import io.bluetape4k.ktor.testing.shouldHaveStatus
import io.bluetape4k.logging.KLogging
import io.bluetape4k.logging.debug
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.server.application.install
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import aws.smithy.kotlin.runtime.net.url.Url as SmithyUrl
import aws.sdk.kotlin.services.s3control.model.CreateAccessGrantRequest
import kotlinx.coroutines.CancellationException
import io.mockk.coEvery

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S3AccessGrantsKtorPluginTest {

    companion object: KLogging()

    private val client = mockk<S3ControlClient>(relaxed = true)
    private val operations = mockk<S3AccessGrantsKtorOperations>(relaxed = true)

    @Test
    fun `runtime toString does not invoke injected operations or client toString`() {
        val injectedOperations = mockk<S3AccessGrantsKtorOperations>()
        val ownedClient = mockk<S3ControlClient>()
        every { injectedOperations.toString() } returns "operations-secret"
        every { ownedClient.toString() } returns "client-secret"

        val rendered = S3AccessGrantsKtorRuntime(injectedOperations, ownedClient).toString()

        rendered shouldNotContain "operations-secret"
        rendered shouldNotContain "client-secret"
        verify(exactly = 0) { injectedOperations.toString() }
        verify(exactly = 0) { ownedClient.toString() }
    }

    @BeforeEach
    fun resetMocks() {
        clearMocks(client, operations)
    }

    @Test
    fun `plugin stores injected operations`() = testApplication {
        application {
            install(AwsKtorCore) {
                ktorCore()
            }
            install(S3AccessGrantsKtorPlugin) {
                s3AccessGrantsOperations = operations
            }
        }

        startApplication()

        application.s3AccessGrants() shouldBeSameInstanceAs operations
        application.s3AccessGrantsOrNull() shouldBeSameInstanceAs operations
        application.attributes[S3AccessGrantsKtorRuntimeKey].operations shouldBeSameInstanceAs operations
    }

    @Test
    fun `plugin operations are available from routes using bluetape4k Ktor core baseline`() = testApplication {
        application {
            install(AwsKtorCore) {
                ktorCore()
            }
            install(S3AccessGrantsKtorPlugin) {
                s3AccessGrantsOperations = operations
            }
            routing {
                get("/access-grants/runtime") {
                    call.application.s3AccessGrants() shouldBeSameInstanceAs operations
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }

        startApplication()

        client.get("/access-grants/runtime") shouldHaveStatus HttpStatusCode.NoContent
    }

    @Test
    fun `plugin does not store operations when disabled`() = testApplication {
        application {
            install(S3AccessGrantsKtorPlugin) {
                enabled = false
            }
        }

        startApplication()

        application.s3AccessGrantsOrNull().shouldBeNull()

        val error = assertFailsWith<IllegalStateException> {
            application.s3AccessGrants()
        }

        log.debug { "error=${error.message}" }
        error.message shouldContain "disabled"
    }

    @Test
    fun `injected operations bypass client only validation`() {
        val runtime = S3AccessGrantsKtorPluginConfig()
            .apply {
                s3AccessGrantsOperations = operations
                endpointOverride = SmithyUrl.parse("http://localhost:4566")
            }
            .toRuntime()
            .shouldNotBeNull()

        runtime.operations shouldBeSameInstanceAs operations
    }

    @Test
    fun `injected client remains application owned`() = runSuspendIO {
        val runtime = S3AccessGrantsKtorPluginConfig()
            .apply {
                s3ControlClient = client
            }
            .toRuntime()
            .shouldNotBeNull()

        runtime.stop()

        verify(exactly = 0) { client.close() }
    }

    @Test
    fun `injected client remains open when operations fail or cancel`() = runSuspendIO {
        val failure = IllegalStateException("AccessDenied")
        val template = S3AccessGrantsKtorTemplate(client)
        coEvery { client.createAccessGrant(any<CreateAccessGrantRequest>()) } throws failure

        assertFailsWith<IllegalStateException> {
            template.createAccessGrant(CreateAccessGrantRequest { accountId = "123456789012" })
        }
        val runtime = S3AccessGrantsKtorRuntime(template)
        runtime.stop()

        verify(exactly = 0) { client.close() }

        clearMocks(client)
        val cancellation = CancellationException("cancelled")
        coEvery { client.createAccessGrant(any<CreateAccessGrantRequest>()) } throws cancellation
        assertFailsWith<CancellationException> {
            template.createAccessGrant(CreateAccessGrantRequest { accountId = "123456789012" })
        }
        runtime.stop()

        verify(exactly = 0) { client.close() }
    }

    @Test
    fun `runtime closes plugin owned client once`() = runSuspendIO {
        val runtime = S3AccessGrantsKtorRuntime(
            operations = operations,
            ownedClient = client,
        )

        runtime.stop()
        runtime.stop()

        verify(exactly = 1) { client.close() }
    }

    @Test
    fun `endpoint override requires region for plugin created client`() {
        val error = assertFailsWith<IllegalArgumentException> {
            S3AccessGrantsKtorPluginConfig()
                .apply {
                    endpointOverride = SmithyUrl.parse("http://localhost:4566")
                }
                .toRuntime()
        }

        log.debug { "error=${error.message}" }
        error.message shouldContain "region"
    }

    @Test
    fun `service customizer runs after shared customizer`() = runSuspendIO {
        val order = mutableListOf<String>()

        val runtime = S3AccessGrantsKtorPluginConfig()
            .apply { s3ControlClient { order += "service" } }
            .toRuntime(
                AwsKtorDefaults(
                    region = "ap-northeast-2",
                    endpointOverride = Url("http://localhost:4566"),
                    s3ControlClientCustomizers = listOf(
                        AwsKtorS3ControlClientCustomizer { order += "shared" }
                    ),
                )
            )
            .shouldNotBeNull()

        order shouldBeEqualTo listOf("shared", "service")
        runtime.stop()
    }
}
