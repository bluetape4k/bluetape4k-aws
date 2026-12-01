import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import dev.detekt.gradle.plugin.getSupportedKotlinVersion
import dev.detekt.gradle.report.ReportMergeTask
import nmcp.NmcpAggregationExtension
import nmcp.NmcpExtension
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.LibraryElements
import org.gradle.api.attributes.Usage
import org.gradle.api.attributes.java.TargetJvmVersion
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SourceSet
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.publish.maven.tasks.GenerateMavenPom
import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import java.security.MessageDigest
import java.util.jar.JarFile
import java.util.jar.JarOutputStream
import java.util.concurrent.TimeUnit

abstract class VerifyDetektCoverage : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val moduleSourceDirectories: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val moduleReports: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mergedReport: RegularFileProperty

    @get:Input
    abstract val expectedModuleCount: Property<Int>

    @TaskAction
    fun verifyCoverage() {
        val sourceDirectories = moduleSourceDirectories.files
        require(sourceDirectories.size == expectedModuleCount.get()) {
            "Expected ${expectedModuleCount.get()} Detekt module source directories, found ${sourceDirectories.size}."
        }
        val noSourceModules = sourceDirectories
            .filter { directory -> directory.walkTopDown().none { it.isFile && it.extension == "kt" } }
            .map(File::getName)
        require(noSourceModules.isEmpty()) {
            "Detekt has no Kotlin sources for published modules: ${noSourceModules.joinToString()}"
        }
        require(moduleReports.files.size == expectedModuleCount.get() && moduleReports.files.all(File::isFile)) {
            "Detekt XML reports are missing for one or more published modules."
        }
        require(mergedReport.get().asFile.isFile) {
            "Merged Detekt report was not created."
        }
    }
}

abstract class VerifyLegacyAbiTask : DefaultTask() {
    @get:Internal
    abstract val repositoryDirectory: DirectoryProperty

    @get:Input
    abstract val moduleDirectory: Property<String>

    @get:Input
    abstract val className: Property<String>

    @get:Input
    abstract val classEntry: Property<String>

    @get:Input
    abstract val fixturePath: Property<String>

    @get:Input
    abstract val enforceImplementationBaseline: Property<Boolean>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFile: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val fixtureDirectory: DirectoryProperty

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    private fun sha256Hex(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes)
        .joinToString("") { byte -> "%02x".format(byte) }

    private fun normalizeJavap(output: String): String = output
        .lineSequence()
        .filterNot { line -> line.startsWith("Compiled from ") }
        .filter { line -> line.isNotBlank() }
        .joinToString("\n") { line -> line.trimEnd() }

    @TaskAction
    fun verifyLegacyAbi() {
        val fixtureDirectory = fixtureDirectory.get().asFile
        val repositoryDirectory = repositoryDirectory.get().asFile
        val jar = File(repositoryDirectory, "${moduleDirectory.get()}/build/libs")
            .listFiles { candidate -> candidate.extension == "jar" }
            ?.toList()
            ?.singleOrNull()
            ?: error("Expected one ${moduleDirectory.get()} JAR under build/libs")
        val sourceHash = sha256Hex(sourceFile.get().asFile.readBytes())
        val expectedSourceHash = File(fixtureDirectory, "source.sha256").readText().trim()
        val sourceMatches = sourceHash == expectedSourceHash
        val bytecode = JarFile(jar).use { archive ->
            val entry = archive.getJarEntry(classEntry.get())
                ?: error("Missing ${classEntry.get()} in ${jar.name}")
            archive.getInputStream(entry).use { it.readBytes() }
        }
        val bytecodeHash = sha256Hex(bytecode)
        val expectedBytecodeHash = File(fixtureDirectory, "bytecode.sha256").readText().trim()
        val bytecodeMatches = bytecodeHash == expectedBytecodeHash
        if (enforceImplementationBaseline.get()) {
            require(sourceMatches) {
                "${className.get()} source implementation baseline changed: expected $expectedSourceHash, actual $sourceHash"
            }
            require(bytecodeMatches) {
                "${className.get()} bytecode implementation baseline changed: expected $expectedBytecodeHash, actual $bytecodeHash"
            }
        }
        val javap = ProcessBuilder("javap", "-classpath", jar.absolutePath, "-public", className.get())
            .redirectErrorStream(true)
            .start()
        val javapOutput = javap.inputStream.bufferedReader().use { it.readText() }
        require(javap.waitFor() == 0) { "javap failed for ${className.get()}: $javapOutput" }
        val expectedSignature = normalizeJavap(File(fixtureDirectory, "javap.txt").readText())
        val actualSignature = normalizeJavap(javapOutput)
        require(actualSignature == expectedSignature) {
            "${className.get()} public signature changed.\nExpected:\n$expectedSignature\nActual:\n$actualSignature"
        }
        require("SqsExtended" !in actualSignature && "S3Extended" !in actualSignature) {
            "Legacy ABI fixture unexpectedly references Issue #455 extension types"
        }
        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(
                groovy.json.JsonOutput.prettyPrint(
                    groovy.json.JsonOutput.toJson(
                        linkedMapOf(
                            "issue" to 455,
                            "className" to className.get(),
                            "implementationBaseline" to linkedMapOf(
                                "enforced" to enforceImplementationBaseline.get(),
                                "sourceSha256" to sourceHash,
                                "expectedSourceSha256" to expectedSourceHash,
                                "sourceMatch" to sourceMatches,
                                "bytecodeSha256" to bytecodeHash,
                                "expectedBytecodeSha256" to expectedBytecodeHash,
                                "bytecodeMatch" to bytecodeMatches,
                            ),
                            "publicSignature" to "matched",
                            "fixture" to fixturePath.get(),
                        ),
                    ),
                ) + "\n",
            )
        }
    }
}

abstract class VerifyAdditiveKinesisAbiTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val productionJar: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val baselineFiles: ConfigurableFileCollection

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    private data class ExpectedMethod(
        val owner: String,
        val signature: String,
        val descriptor: String,
    )

    private fun parseMethods(owner: String, lines: List<String>, source: String): List<ExpectedMethod> {
        return lines.mapIndexedNotNull { index, line ->
            if (!line.startsWith("public static ")) {
                null
            } else {
                ExpectedMethod(
                    owner = owner,
                    signature = line.trim(),
                    descriptor = lines.getOrNull(index + 1)?.trim()
                        ?.takeIf { it.startsWith("descriptor: ") }
                        ?: error("Missing descriptor after $source:${index + 1}"),
                )
            }
        }
    }

    private fun readExpectedMethods(file: File): List<ExpectedMethod> {
        val lines = file.readLines()
        val owner = lines.single { it.startsWith("CLASS ") }.removePrefix("CLASS ")
        return parseMethods(owner, lines, file.path)
    }

    @TaskAction
    fun verifyAdditiveAbi() {
        val jar = productionJar.get().asFile
        val expected = baselineFiles.files.sortedBy(File::getName).flatMap(::readExpectedMethods)
        require(expected.size == 12) {
            "Expected exactly 12 pre-change Kinesis methods, found ${expected.size}"
        }

        expected.groupBy(ExpectedMethod::owner).forEach { (owner, methods) ->
            val javap = ProcessBuilder("javap", "-classpath", jar.absolutePath, "-public", "-s", owner)
                .redirectErrorStream(true)
                .start()
            val output = javap.inputStream.bufferedReader().use { it.readText() }
            require(javap.waitFor() == 0) { "javap failed for $owner: $output" }
            val normalized = output.lineSequence().map(String::trim).filter(String::isNotBlank).toList()
            val actual = parseMethods(owner, normalized, "javap:$owner")
            methods.forEach { method ->
                require(method in actual) {
                    "Missing pre-change Kinesis ABI method in ${jar.name}:\n${method.signature}\n${method.descriptor}"
                }
            }
        }

        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(
                groovy.json.JsonOutput.prettyPrint(
                    groovy.json.JsonOutput.toJson(
                        linkedMapOf(
                            "issue" to 620,
                            "status" to "passed",
                            "policy" to "additive",
                            "legacyMethodCount" to expected.size,
                            "owners" to expected.map(ExpectedMethod::owner).distinct().sorted(),
                        ),
                    ),
                ) + "\n",
            )
        }
    }
}

abstract class VerifyKinesisDryRunFixtureIntegrityTask : DefaultTask() {
    @get:Internal
    abstract val fixtureRoot: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val fixtureFiles: ConfigurableFileCollection

    @get:Input
    abstract val expectedSha256: MapProperty<String, String>

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    private fun sha256(file: File): String = MessageDigest.getInstance("SHA-256")
        .digest(file.readBytes())
        .joinToString("") { byte -> "%02x".format(byte) }

    @TaskAction
    fun verifyIntegrity() {
        val root = fixtureRoot.get().asFile.toPath()
        val actual = fixtureFiles.files.associate { file ->
            root.relativize(file.toPath()).toString() to sha256(file)
        }.toSortedMap()
        val expected = expectedSha256.get().toSortedMap()
        require(actual.keys == expected.keys) {
            "Kinesis pre-change fixture file set changed: expected=${expected.keys}, actual=${actual.keys}"
        }
        val drift = actual.filter { (path, digest) -> expected[path] != digest }
        require(drift.isEmpty()) {
            "Kinesis pre-change fixture digest changed: " +
                drift.entries.joinToString { (path, digest) -> "$path=$digest expected=${expected[path]}" }
        }

        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(
                groovy.json.JsonOutput.prettyPrint(
                    groovy.json.JsonOutput.toJson(
                        linkedMapOf(
                            "issue" to 620,
                            "status" to "passed",
                            "baseCommit" to "f07015b6e9a3e6aceb4f301081b502cb88eb40c3",
                            "sha256" to actual,
                        ),
                    ),
                ) + "\n",
            )
        }
    }
}

data class KinesisLegacyReference(
    val owner: String,
    val method: String,
    val descriptor: String,
)

abstract class VerifyKinesisLegacyClasspathTask : DefaultTask() {
    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    @get:Optional
    @get:Input
    abstract val forbiddenJarPath: Property<String>

    @get:Optional
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val requiredStubOutput: DirectoryProperty

    @get:Optional
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val forbiddenStubOutput: DirectoryProperty

    @get:Input
    abstract val requireProductionJar: Property<Boolean>

    @TaskAction
    fun verifyClasspath() {
        val entries = classpath.files
        val forbiddenPath = forbiddenJarPath.orNull?.let(::File)?.canonicalFile
        val hasForbiddenJar = forbiddenPath != null && entries.any { it.canonicalFile == forbiddenPath }
        if (requireProductionJar.get()) {
            require(forbiddenPath != null) {
                "Kinesis legacy runtime classpath verification requires the production JAR input"
            }
            require(hasForbiddenJar) {
                "Kinesis legacy runtime classpath must contain the production JAR"
            }
        } else {
            require(!hasForbiddenJar) {
                "Kinesis legacy compile classpath must not contain the production JAR"
            }
        }

        if (requiredStubOutput.isPresent) {
            val stubOutput = requiredStubOutput.get().asFile.canonicalFile
            require(entries.any { it.canonicalFile == stubOutput }) {
                "Kinesis legacy consumer compile classpath must contain the pre-change stub output"
            }
        }
        if (forbiddenStubOutput.isPresent) {
            val stubOutput = forbiddenStubOutput.get().asFile.canonicalFile
            require(entries.none { it.canonicalFile == stubOutput }) {
                "Kinesis legacy runtime classpath must not contain the pre-change stub output"
            }
        }
    }
}

abstract class VerifyKinesisDryRunLegacyInvocationsTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val baselineFiles: ConfigurableFileCollection

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val consumerClasses: DirectoryProperty

    @TaskAction
    fun verifyInvocations() {
        val expected = baselineFiles.files.sortedBy(File::getName).flatMap { fixture ->
            val lines = fixture.readLines()
            val owner = lines.single { it.startsWith("CLASS ") }
                .removePrefix("CLASS ")
                .replace('.', '/')
            lines.mapIndexedNotNull { index, line ->
                if (!line.startsWith("public static ")) {
                    null
                } else {
                    val method = Regex(" ([^ (]+)\\(").find(line)?.groupValues?.get(1)
                        ?: error("Cannot parse method from ${fixture.path}:${index + 1}")
                    val descriptor = lines.getOrNull(index + 1)?.removePrefix("descriptor: ")?.trim()
                        ?: error("Missing descriptor after ${fixture.path}:${index + 1}")
                    KinesisLegacyReference(owner, method, descriptor)
                }
            }
        }
        require(expected.size == 12) { "Expected exactly 12 legacy Kinesis references, found ${expected.size}" }

        val outputDirectory = consumerClasses.get().asFile
        val javap = ProcessBuilder(
            "javap",
            "-classpath",
            outputDirectory.absolutePath,
            "-p",
            "-c",
            "-s",
            "io.bluetape4k.aws.kotlin.kinesis.KinesisDryRunLegacyConsumer",
        ).redirectErrorStream(true).start()
        val output = javap.inputStream.bufferedReader().use { it.readText() }
        require(javap.waitFor() == 0) { "javap failed for isolated Kinesis legacy consumer: $output" }
        expected.forEach { reference ->
            val token = "Method ${reference.owner}.${reference.method}:${reference.descriptor}"
            require(token in output) { "Missing exact legacy invocation: $token" }
        }
    }
}

abstract class VerifyAwsJavaLegacyRequestInvocationsTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val baselineFile: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val consumerClasses: DirectoryProperty

    @get:Input
    abstract val consumerClassName: Property<String>

    @get:Input
    abstract val expectedBaselineSha256: Property<String>

    @get:Input
    abstract val expectedReferenceCount: Property<Int>

    @TaskAction
    fun verifyInvocations() {
        val baseline = baselineFile.get().asFile
        val baselineSha256 = MessageDigest.getInstance("SHA-256")
            .digest(baseline.readBytes())
            .joinToString("") { byte -> "%02x".format(byte) }
        require(baselineSha256 == expectedBaselineSha256.get()) {
            "Legacy AWS Java ABI baseline digest changed: $baselineSha256"
        }

        val expected = baseline.readLines()
            .asSequence()
            .filter(String::isNotBlank)
            .map { line ->
                val fields = line.trim().split(" ", limit = 3)
                require(fields.size == 3) { "Invalid legacy AWS Java ABI fixture line: $line" }
                "Method ${fields[0].replace('.', '/')}.${fields[1]}:${fields[2]}"
            }
            .toList()
        require(expected.size == expectedReferenceCount.get()) {
            "Expected exactly ${expectedReferenceCount.get()} legacy AWS Java references, found ${expected.size}"
        }

        val outputDirectory = consumerClasses.get().asFile
        val javap = ProcessBuilder(
            "javap",
            "-classpath",
            outputDirectory.absolutePath,
            "-p",
            "-c",
            "-s",
            consumerClassName.get(),
        ).redirectErrorStream(true).start()
        val output = javap.inputStream.bufferedReader().use { it.readText() }
        require(javap.waitFor() == 0) {
            "javap failed for legacy AWS Java consumer: $output"
        }
        expected.forEach { reference ->
            require(reference in output) {
                "Missing exact legacy AWS Java invocation: $reference"
            }
        }
    }
}

abstract class WriteCompatibilityReportTask : DefaultTask() {
    @get:Input
    abstract val checks: ListProperty<String>

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @TaskAction
    fun writeReport() {
        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(
                groovy.json.JsonOutput.prettyPrint(
                    groovy.json.JsonOutput.toJson(
                        linkedMapOf(
                            "status" to "passed",
                            "checks" to checks.get(),
                            "optionalSdkIsolation" to "aws-spring-boot:compatibilityTest",
                            "baselinePolicy" to "public signature gate is separate from implementation baseline audit",
                        ),
                    ),
                ) + "\n",
            )
        }
    }
}

abstract class VerifyIssue707AccessGrantsPreChangeJarsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val jarDirectory: DirectoryProperty

    private fun singleJar(prefix: String): File {
        val jars = jarDirectory.get().asFile.listFiles { file ->
            file.isFile && file.extension == "jar" && file.name.startsWith(prefix) &&
                !file.name.endsWith("-sources.jar") && !file.name.endsWith("-javadoc.jar")
        }?.toList().orEmpty()
        require(jars.size == 1) {
            "Expected exactly one pre-change JAR with prefix $prefix in ${jarDirectory.get().asFile.path}, found ${jars.map(File::getName)}"
        }
        return jars.single()
    }

    private fun publicSignature(jar: File, className: String): String {
        val process = ProcessBuilder("javap", "-classpath", jar.absolutePath, "-public", className)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        require(process.waitFor() == 0) { "javap failed for $className: $output" }
        return output
    }

    @TaskAction
    fun verify() {
        val managementMethods = listOf(
            "createAccessGrant",
            "getAccessGrant",
            "deleteAccessGrant",
            "createAccessGrantsInstance",
            "getAccessGrantsInstance",
            "deleteAccessGrantsInstance",
            "createAccessGrantsLocation",
            "getAccessGrantsLocation",
            "updateAccessGrantsLocation",
            "deleteAccessGrantsLocation",
        )
        val springSignature = publicSignature(
            singleJar("bluetape4k-aws-spring-boot-"),
            "io.bluetape4k.aws.spring.s3.accessgrants.S3AccessGrantsOperations",
        )
        val ktorSignature = publicSignature(
            singleJar("bluetape4k-aws-ktor-"),
            "io.bluetape4k.aws.ktor.s3.accessgrants.S3AccessGrantsKtorOperations",
        )
        managementMethods.forEach { method ->
            require(" $method(" !in springSignature) {
                "Develop baseline Spring Access Grants interface unexpectedly contains $method"
            }
            require(" $method(" !in ktorSignature) {
                "Develop baseline Ktor Access Grants interface unexpectedly contains $method"
            }
        }
        listOf(
            "getDataAccess",
            "listCallerAccessGrants",
            "listAccessGrants",
            "listAccessGrantsInstances",
            "listAccessGrantsLocations",
        ).forEach { method ->
            require(" $method(" in springSignature) { "Develop baseline Spring interface is missing $method" }
            require(" $method(" in ktorSignature) { "Develop baseline Ktor interface is missing $method" }
        }
    }
}

abstract class VerifyIssue707AccessGrantsLegacyBytecodeTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val springClasses: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val ktorClasses: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val springProductionJars: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val ktorProductionJars: DirectoryProperty

    @get:Classpath
    abstract val springDependencies: ConfigurableFileCollection

    @get:Classpath
    abstract val ktorDependencies: ConfigurableFileCollection

    private val managementMethods = listOf(
        "createAccessGrant",
        "getAccessGrant",
        "deleteAccessGrant",
        "createAccessGrantsInstance",
        "getAccessGrantsInstance",
        "deleteAccessGrantsInstance",
        "createAccessGrantsLocation",
        "getAccessGrantsLocation",
        "updateAccessGrantsLocation",
        "deleteAccessGrantsLocation",
    )

    private fun productionJar(directory: File, prefix: String): File {
        val jars = directory.listFiles { file ->
            file.isFile && file.extension == "jar" && file.name.startsWith(prefix) &&
                !file.name.endsWith("-sources.jar") && !file.name.endsWith("-javadoc.jar")
        }?.toList().orEmpty()
        require(jars.size == 1) {
            "Expected exactly one production JAR with prefix $prefix in ${directory.path}, found ${jars.map(File::getName)}"
        }
        return jars.single()
    }

    private fun runConsumer(
        label: String,
        mainClass: String,
        classes: File,
        productionJarDirectory: File,
        productionJarPrefix: String,
        dependencies: Set<File>,
    ) {
        val productionJar = productionJar(productionJarDirectory, productionJarPrefix)
        val classpath = (listOf(classes, productionJar) + dependencies)
            .joinToString(File.pathSeparator, transform = File::getAbsolutePath)
        val process = ProcessBuilder("java", "-cp", classpath, mainClass)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        require(process.waitFor() == 0) {
            "$label legacy consumer failed: $output"
        }
        require("ISSUE-707-LEGACY-COMPATIBLE" in output) {
            "$label legacy consumer did not print ISSUE-707-LEGACY-COMPATIBLE: $output"
        }

        val javap = ProcessBuilder("javap", "-classpath", classes.absolutePath, "-c", "-v", mainClass)
            .redirectErrorStream(true)
            .start()
        val bytecode = javap.inputStream.bufferedReader().use { it.readText() }
        require(javap.waitFor() == 0) {
            "$label legacy consumer javap failed: $bytecode"
        }
        val directManagementReferences = managementMethods.filter { method ->
            ".${method}:" in bytecode
        }
        require(directManagementReferences.isEmpty()) {
            "$label legacy consumer directly references new management methods: $directManagementReferences"
        }
    }

    @TaskAction
    fun verify() {
        runConsumer(
            label = "Spring",
            mainClass = "io.bluetape4k.aws.spring.s3.accessgrants.fixture.LegacyS3AccessGrantsConsumer",
            classes = springClasses.get().asFile,
            productionJarDirectory = springProductionJars.get().asFile,
            productionJarPrefix = "bluetape4k-aws-spring-boot-",
            dependencies = springDependencies.files,
        )
        runConsumer(
            label = "Ktor",
            mainClass = "io.bluetape4k.aws.ktor.s3.accessgrants.fixture.LegacyS3AccessGrantsKtorConsumer",
            classes = ktorClasses.get().asFile,
            productionJarDirectory = ktorProductionJars.get().asFile,
            productionJarPrefix = "bluetape4k-aws-ktor-",
            dependencies = ktorDependencies.files,
        )
    }
}

plugins {
    base
    `maven-publish`
    signing
    alias(bt4k.plugins.kotlin.jvm)

    alias(bt4k.plugins.kotlin.spring) apply false
    alias(bt4k.plugins.kotlin.allopen) apply false
    alias(bt4k.plugins.kotlin.noarg) apply false
    alias(bt4k.plugins.kotlinx.atomicfu)

    alias(bt4k.plugins.detekt.dev) apply false
    alias(bt4k.plugins.dependency.management)

    alias(bt4k.plugins.dokka)
    alias(bt4k.plugins.test.logger)

    alias(bt4k.plugins.nmcp.aggregation)
    alias(bt4k.plugins.nmcp) apply false

    alias(bt4k.plugins.kover) apply false
    alias(bt4k.plugins.graalvm.native) apply false
    alias(bt4k.plugins.exposed.plugin) apply false
}

val rootLibs = libs
val rootBt4k = bt4k
val rootDependencies = dependencies
val bt4kCatalog = extensions.getByType<org.gradle.api.artifacts.VersionCatalogsExtension>().named("bt4k")
fun bt4kLibrary(alias: String) = bt4kCatalog.findLibrary(alias).get()
fun bt4kVersion(alias: String): String {
    val version = bt4kCatalog.findVersion(alias).get()
    return version.requiredVersion
        .ifBlank { version.preferredVersion }
        .ifBlank { version.strictVersion }
}

val requestedTaskNames = gradle.startParameter.taskNames
val shouldApplyDetekt = requestedTaskNames.any { it.contains("detekt", ignoreCase = true) }
val shouldApplyKover = requestedTaskNames.any {
    it.contains("kover", ignoreCase = true) || it.contains("coverage", ignoreCase = true)
}
val shouldApplyNative = requestedTaskNames.any {
    it.contains("native", ignoreCase = true) ||
        it.contains("processAot", ignoreCase = true) ||
        it.contains("processTestAot", ignoreCase = true)
}

if (shouldApplyKover) {
    apply(plugin = "org.jetbrains.kotlinx.kover")
}

val publishedKotlinProjects = subprojects.filter { project ->
    project.name != "bluetape4k-aws-bom" && !project.path.contains("examples")
}
val detektReportMerge = tasks.register<ReportMergeTask>("detektReportMerge") {
    description = "Merges Detekt XML reports from published Kotlin modules."
    group = "verification"
    output.set(layout.buildDirectory.file("reports/detekt/merged.xml"))
}
val verifyDetektCoverage = tasks.register<VerifyDetektCoverage>("verifyDetektCoverage") {
    description = "Verifies Detekt analyzes every published Kotlin module and produces reports."
    group = "verification"
    dependsOn(detektReportMerge)
    expectedModuleCount.set(publishedKotlinProjects.size)
    moduleSourceDirectories.from(publishedKotlinProjects.map { it.layout.projectDirectory.dir("src") })
    mergedReport.set(detektReportMerge.flatMap { it.output })
}
tasks.register("detekt") {
    description = "Runs Detekt for every published Kotlin module and verifies the merged report."
    group = "verification"
    dependsOn(verifyDetektCoverage)
}


val centralPublishing = resolveCentralPublishingConfig()
val centralUser: String = centralPublishing.username
val centralPassword: String = centralPublishing.password
val centralSnapshotsParallelism: Int = providers
    .gradleProperty("centralSnapshotsParallelism")
    .map(String::toInt)
    .orElse(4)
    .get()

val projectGroup: String = providers.gradleProperty("projectGroup").get()
val baseVersion: String = providers.gradleProperty("baseVersion").get()
val snapshotVersion: String = providers.gradleProperty("snapshotVersion").get()

val awsKtorSqsConsumerFixtureClasspath = configurations.create("awsKtorSqsConsumerFixtureClasspath") {
    isCanBeConsumed = false
    isCanBeResolved = true
    resolutionStrategy.eachDependency {
        when (requested.group) {
            "software.amazon.awssdk" -> useVersion(bt4kVersion("aws2"))
            "aws.sdk.kotlin" -> useVersion(bt4kVersion("aws-kotlin"))
            "io.ktor" -> useVersion(bt4kVersion("ktor"))
            "org.jetbrains.kotlinx" -> if (requested.name.startsWith("kotlinx-coroutines")) {
                useVersion(bt4kVersion("kotlinx-coroutines"))
            }
        }
        because("consumer fixture resolves versions from the central bt4k catalog")
    }
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val awsSpringSqsConsumerFixtureClasspath = configurations.create("awsSpringSqsConsumerFixtureClasspath") {
    isCanBeConsumed = false
    isCanBeResolved = true
    resolutionStrategy.eachDependency {
        when (requested.group) {
            "software.amazon.awssdk" -> useVersion(bt4kVersion("aws2"))
            "org.jetbrains.kotlinx" -> if (requested.name.startsWith("kotlinx-coroutines")) {
                useVersion(bt4kVersion("kotlinx-coroutines"))
            }
        }
        because("consumer fixture resolves versions from the central bt4k catalog")
    }
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val awsSpringSnsConsumerFixtureClasspath = configurations.create("awsSpringSnsConsumerFixtureClasspath") {
    isCanBeConsumed = false
    isCanBeResolved = true
    resolutionStrategy.eachDependency {
        when (requested.group) {
            "software.amazon.awssdk" -> useVersion(bt4kVersion("aws2"))
            "org.jetbrains.kotlinx" -> if (requested.name.startsWith("kotlinx-coroutines")) {
                useVersion(bt4kVersion("kotlinx-coroutines"))
            }
        }
        because("consumer fixture resolves versions from the central bt4k catalog")
    }
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val awsSpringModulithConsumerFixtureClasspath = configurations.create("awsSpringModulithConsumerFixtureClasspath") {
    isCanBeConsumed = false
    isCanBeResolved = true
    resolutionStrategy.eachDependency {
        when (requested.group) {
            "software.amazon.awssdk" -> useVersion(bt4kVersion("aws2"))
            "org.jetbrains.kotlinx" -> if (requested.name.startsWith("kotlinx-coroutines")) {
                useVersion(bt4kVersion("kotlinx-coroutines"))
            }
        }
        because("consumer fixture resolves versions from the central bt4k catalog")
    }
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

fun Configuration.configureBedrockConsumerFixtureVersions() {
    isCanBeConsumed = false
    isCanBeResolved = true
    resolutionStrategy.eachDependency {
        when (requested.group) {
            "software.amazon.awssdk" -> useVersion(bt4kVersion("aws2"))
            "aws.sdk.kotlin" -> useVersion(bt4kVersion("aws-kotlin"))
            "org.jetbrains.kotlinx" -> if (requested.name.startsWith("kotlinx-coroutines")) {
                useVersion(bt4kVersion("kotlinx-coroutines"))
            }
        }
        because("consumer fixture resolves versions from the central bt4k catalog")
    }
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val bedrockJavaConsumerFixtureClasspath =
    configurations.create("bedrockJavaConsumerFixtureClasspath") {
        configureBedrockConsumerFixtureVersions()
    }
val bedrockKotlinConsumerFixtureClasspath =
    configurations.create("bedrockKotlinConsumerFixtureClasspath") {
        configureBedrockConsumerFixtureVersions()
    }

val omittedConsumerFixtureService = providers.gradleProperty("consumerFixtureOmit").orNull

fun Configuration.configureAwsServiceConsumerFixtureVersions() {
    isCanBeConsumed = false
    isCanBeResolved = true
    resolutionStrategy.eachDependency {
        when (requested.group) {
            "software.amazon.awssdk" -> useVersion(bt4kVersion("aws2"))
            "aws.sdk.kotlin" -> useVersion(bt4kVersion("aws-kotlin"))
            "org.jetbrains.kotlinx" -> if (requested.name.startsWith("kotlinx-coroutines")) {
                useVersion(bt4kVersion("kotlinx-coroutines"))
            }
        }
        because("consumer fixture resolves versions from the central bt4k catalog")
    }
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val awsJavaServiceConsumerFixtureClasspath =
    configurations.create("awsJavaServiceConsumerFixtureClasspath") {
        configureAwsServiceConsumerFixtureVersions()
    }
val awsKotlinServiceConsumerFixtureClasspath =
    configurations.create("awsKotlinServiceConsumerFixtureClasspath") {
        configureAwsServiceConsumerFixtureVersions()
    }
val kinesisDryRunLegacyDependencies = configurations.create("kinesisDryRunLegacyDependencies") {
    configureAwsServiceConsumerFixtureVersions()
}
val awsJavaLegacyRequestDependencies = configurations.create("awsJavaLegacyRequestDependencies") {
    configureAwsServiceConsumerFixtureVersions()
}
val awsJavaSfnInlineEvolutionDependencies = configurations.create("awsJavaSfnInlineEvolutionDependencies") {
    configureAwsServiceConsumerFixtureVersions()
}
val awsKotlinS3TablesInlineEvolutionDependencies =
    configurations.create("awsKotlinS3TablesInlineEvolutionDependencies") {
        configureAwsServiceConsumerFixtureVersions()
    }
val issue707SpringLegacyDependencies = configurations.create("issue707SpringLegacyDependencies") {
    configureAwsServiceConsumerFixtureVersions()
}
val issue707KtorLegacyDependencies = configurations.create("issue707KtorLegacyDependencies") {
    configureAwsServiceConsumerFixtureVersions()
}

fun addConsumerFixtureDependency(
    configuration: Configuration,
    serviceKey: String,
    dependency: Any,
) {
    if (omittedConsumerFixtureService != serviceKey) {
        rootDependencies.add(configuration.name, dependency)
    }
}

dependencies {
    awsKtorSqsConsumerFixtureClasspath(project(":bluetape4k-aws-ktor"))
    awsKtorSqsConsumerFixtureClasspath(libs.ktor.server.core)

    awsSpringSqsConsumerFixtureClasspath(project(":bluetape4k-aws-spring-boot"))
    awsSpringSqsConsumerFixtureClasspath(platform(bt4k.spring.boot4.dependencies))
    awsSpringSqsConsumerFixtureClasspath(libs.aws2.sqs)
    awsSpringSqsConsumerFixtureClasspath(libs.kotlinx.coroutines.core)
    awsSpringSqsConsumerFixtureClasspath(libs.spring.context.support)
    awsSpringSqsConsumerFixtureClasspath(bt4k.bluetape4k.io)
    awsSpringSqsConsumerFixtureClasspath(bt4k.bluetape4k.coroutines)

    awsSpringSnsConsumerFixtureClasspath(project(":bluetape4k-aws-spring-boot"))
    awsSpringSnsConsumerFixtureClasspath(platform(bt4k.spring.boot4.dependencies))
    awsSpringSnsConsumerFixtureClasspath(libs.aws2.sns)
    awsSpringSnsConsumerFixtureClasspath(libs.kotlinx.coroutines.core)
    awsSpringSnsConsumerFixtureClasspath(libs.spring.context.support)
    awsSpringSnsConsumerFixtureClasspath(bt4k.bluetape4k.io)
    awsSpringSnsConsumerFixtureClasspath(bt4k.bluetape4k.coroutines)

    awsSpringModulithConsumerFixtureClasspath(project(":bluetape4k-aws-spring-boot"))
    awsSpringModulithConsumerFixtureClasspath(platform(bt4k.spring.boot4.dependencies))
    awsSpringModulithConsumerFixtureClasspath(libs.aws2.sns)
    awsSpringModulithConsumerFixtureClasspath(libs.aws2.sqs)
    awsSpringModulithConsumerFixtureClasspath(libs.aws2.sns.message.manager)
    awsSpringModulithConsumerFixtureClasspath(platform(bt4k.spring.modulith.bom))
    awsSpringModulithConsumerFixtureClasspath(libs.spring.modulith.events.api)
    awsSpringModulithConsumerFixtureClasspath(libs.spring.modulith.events.core)
    awsSpringModulithConsumerFixtureClasspath(libs.spring.modulith.events.jackson)
    awsSpringModulithConsumerFixtureClasspath(libs.kotlinx.coroutines.core)
    awsSpringModulithConsumerFixtureClasspath(libs.spring.context.support)

    bedrockJavaConsumerFixtureClasspath(project(":bluetape4k-aws-java"))
    bedrockJavaConsumerFixtureClasspath(libs.aws2.bedrock.runtime)
    bedrockJavaConsumerFixtureClasspath(bt4kLibrary("bluetape4k-coroutines"))
    bedrockJavaConsumerFixtureClasspath(libs.kotlinx.coroutines.core)
    bedrockJavaConsumerFixtureClasspath(libs.kotlinx.coroutines.reactive)

    bedrockKotlinConsumerFixtureClasspath(project(":bluetape4k-aws-kotlin"))
    bedrockKotlinConsumerFixtureClasspath(libs.aws.kotlin.bedrock.runtime)
    bedrockKotlinConsumerFixtureClasspath(bt4kLibrary("bluetape4k-coroutines"))
    bedrockKotlinConsumerFixtureClasspath(libs.kotlinx.coroutines.core)

    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:module", project(":bluetape4k-aws-java"))
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:s3", libs.aws2.s3)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:s3tables", libs.aws2.s3tables)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:s3-transfer", libs.aws2.s3.transfer.manager)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:crt", bt4k.aws2.aws.crt)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:dynamodb", libs.aws2.dynamodb.enhanced)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:sns", libs.aws2.sns)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:sqs", libs.aws2.sqs)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:kms", libs.aws2.kms)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:ses", libs.aws2.ses)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:cloudwatch", libs.aws2.cloudwatch)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:kinesis", libs.aws2.kinesis)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:scheduler", libs.aws2.scheduler)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:sfn", libs.aws2.sfn)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:lambda", libs.aws2.lambda)
    addConsumerFixtureDependency(awsJavaServiceConsumerFixtureClasspath, "aws-java:sts", libs.aws2.sts)
    awsJavaServiceConsumerFixtureClasspath(bt4kLibrary("bluetape4k-coroutines"))
    awsJavaServiceConsumerFixtureClasspath(libs.kotlinx.coroutines.core)

    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:module", project(":bluetape4k-aws-kotlin"))
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:s3", libs.aws.kotlin.s3)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:s3tables", libs.aws.kotlin.s3tables)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:dynamodb", libs.aws.kotlin.dynamodb)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:dynamodbstreams", libs.aws.kotlin.dynamodbstreams)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:sns", libs.aws.kotlin.sns)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:sqs", libs.aws.kotlin.sqs)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:kms", libs.aws.kotlin.kms)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:ses", libs.aws.kotlin.ses)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:cloudwatch", libs.aws.kotlin.cloudwatch)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:kinesis", libs.aws.kotlin.kinesis)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:scheduler", libs.aws.kotlin.scheduler)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:sfn", libs.aws.kotlin.sfn)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:lambda", libs.aws.kotlin.lambda)
    addConsumerFixtureDependency(awsKotlinServiceConsumerFixtureClasspath, "aws-kotlin:sts", libs.aws.kotlin.sts)
    awsKotlinServiceConsumerFixtureClasspath(bt4kLibrary("bluetape4k-coroutines"))
    awsKotlinServiceConsumerFixtureClasspath(libs.kotlinx.coroutines.core)

    kinesisDryRunLegacyDependencies(libs.aws.kotlin.kinesis)
    kinesisDryRunLegacyDependencies(rootLibs.kotlin.stdlib)

    awsJavaLegacyRequestDependencies(libs.aws2.s3)
    awsJavaLegacyRequestDependencies(libs.aws2.sqs)
    awsJavaLegacyRequestDependencies(libs.aws2.kms)
    awsJavaLegacyRequestDependencies(libs.aws2.kinesis)
    awsJavaLegacyRequestDependencies(libs.aws2.sns)
    awsJavaLegacyRequestDependencies(rootLibs.kotlin.stdlib)
    awsJavaLegacyRequestDependencies(bt4k.bluetape4k.core)
    awsJavaLegacyRequestDependencies(bt4k.bluetape4k.io)
    awsJavaLegacyRequestDependencies(bt4k.bluetape4k.netty)
    awsJavaLegacyRequestDependencies(bt4k.bluetape4k.idgenerators)

    awsJavaSfnInlineEvolutionDependencies(libs.aws2.sfn)
    awsJavaSfnInlineEvolutionDependencies(rootLibs.kotlin.stdlib)
    awsJavaSfnInlineEvolutionDependencies(bt4k.bluetape4k.coroutines)
    awsJavaSfnInlineEvolutionDependencies(libs.kotlinx.coroutines.core)

    awsKotlinS3TablesInlineEvolutionDependencies(libs.aws.kotlin.s3tables)
    awsKotlinS3TablesInlineEvolutionDependencies(rootLibs.kotlin.stdlib)

    issue707SpringLegacyDependencies(libs.aws2.s3control)
    issue707SpringLegacyDependencies(rootLibs.kotlin.stdlib)
    issue707SpringLegacyDependencies(libs.kotlinx.coroutines.core)

    issue707KtorLegacyDependencies(libs.aws.kotlin.s3control)
    issue707KtorLegacyDependencies(rootLibs.kotlin.stdlib)
    issue707KtorLegacyDependencies(libs.kotlinx.coroutines.core)
}

val awsKtorSqsConsumerFixtureSourceSet = sourceSets.create("awsKtorSqsConsumerFixture")
tasks.named<JavaCompile>(awsKtorSqsConsumerFixtureSourceSet.compileJavaTaskName) {
    options.release.set(25)
}
val awsKtorSqsConsumerFixtureKotlinCompile =
    tasks.named<KotlinJvmCompile>(awsKtorSqsConsumerFixtureSourceSet.getCompileTaskName("kotlin")) {
        source(file("aws-ktor/src/consumerFixture/kotlin/io/bluetape4k/aws/ktor/consumerfixture/AwsKtorConsumerFixture.kt"))
        libraries.setFrom(awsKtorSqsConsumerFixtureClasspath)
        destinationDirectory.set(layout.buildDirectory.dir("consumer-fixtures/aws-ktor-sqs/classes"))
        compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
        compilerOptions.freeCompilerArgs.add("-jvm-default=enable")
        dependsOn(":bluetape4k-aws-ktor:jar")
    }
val compileAwsKtorSqsConsumerFixture = tasks.register("compileAwsKtorSqsConsumerFixture") {
    description = "Compiles a Kotlin external consumer against aws-ktor API dependencies."
    group = "verification"
    dependsOn(awsKtorSqsConsumerFixtureKotlinCompile)
}

fun registerSqsConsumerFixtureCompile(
    name: String,
    sourceFile: String,
    outputPath: String,
): TaskProvider<out Task> {
    val sourceSetName = name.removePrefix("compile").replaceFirstChar(Char::lowercase)
    val sourceSet: SourceSet = sourceSets.create(sourceSetName)
    tasks.named<JavaCompile>(sourceSet.compileJavaTaskName) {
        options.release.set(25)
    }
    val kotlinCompile = tasks.named<KotlinJvmCompile>(sourceSet.getCompileTaskName("kotlin")) {
        source(fileTree("aws-spring-boot/src/consumerFixture/kotlin") { include(sourceFile) })
        libraries.setFrom(awsSpringSqsConsumerFixtureClasspath)
        destinationDirectory.set(layout.buildDirectory.dir(outputPath))
        compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
        compilerOptions.freeCompilerArgs.add("-jvm-default=enable")
        dependsOn(":bluetape4k-aws-spring-boot:jar")
    }
    return tasks.register(name) {
        description = "Compiles an external SQS consumer compatibility fixture."
        group = "verification"
        dependsOn(kotlinCompile)
    }
}

fun registerSnsConsumerFixtureCompile(
    name: String,
    sourceFile: String,
    outputPath: String,
): TaskProvider<out Task> {
    val sourceSetName = name.removePrefix("compile").replaceFirstChar(Char::lowercase)
    val sourceSet: SourceSet = sourceSets.create(sourceSetName)
    tasks.named<JavaCompile>(sourceSet.compileJavaTaskName) {
        options.release.set(25)
    }
    val kotlinCompile = tasks.named<KotlinJvmCompile>(sourceSet.getCompileTaskName("kotlin")) {
        source(fileTree("aws-spring-boot/src/consumerFixture/kotlin") { include(sourceFile) })
        libraries.setFrom(awsSpringSnsConsumerFixtureClasspath)
        destinationDirectory.set(layout.buildDirectory.dir(outputPath))
        compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
        compilerOptions.freeCompilerArgs.add("-jvm-default=enable")
        dependsOn(":bluetape4k-aws-spring-boot:jar")
    }
    return tasks.register(name) {
        description = "Compiles an external SNS consumer compatibility fixture."
        group = "verification"
        dependsOn(kotlinCompile)
    }
}

val compileSqsOperationsLegacyConsumerFixture = registerSqsConsumerFixtureCompile(
    name = "compileSqsOperationsLegacyConsumerFixture",
    sourceFile = "io/bluetape4k/aws/spring/sqs/consumer/LegacySqsOperationsFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-sqs/operations-legacy/classes",
)
val compileSqsPropertiesLegacyConsumerFixture = registerSqsConsumerFixtureCompile(
    name = "compileSqsPropertiesLegacyConsumerFixture",
    sourceFile = "io/bluetape4k/aws/spring/sqs/consumer/LegacySqsPropertiesFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-sqs/properties-legacy/classes",
)
val compileSqsListenerAnnotationLegacyConsumerFixture = registerSqsConsumerFixtureCompile(
    name = "compileSqsListenerAnnotationLegacyConsumerFixture",
    sourceFile = "io/bluetape4k/aws/spring/sqs/consumer/LegacySqsListenerAnnotationFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-sqs/annotation-legacy/classes",
)
val compileSqsListenerInterceptorLegacyConsumerFixture = registerSqsConsumerFixtureCompile(
    name = "compileSqsListenerInterceptorLegacyConsumerFixture",
    sourceFile = "io/bluetape4k/aws/spring/sqs/consumer/LegacySqsListenerInterceptorFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-sqs/interceptor-legacy/classes",
)
val compileSqsBatchConsumerFixture = registerSqsConsumerFixtureCompile(
    name = "compileSqsBatchConsumerFixture",
    sourceFile = "io/bluetape4k/aws/spring/sqs/consumer/SqsBatchConsumerFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-sqs/batch/classes",
)
val compileSnsOperationsLegacyConsumerFixture = registerSnsConsumerFixtureCompile(
    name = "compileSnsOperationsLegacyConsumerFixture",
    sourceFile = "io/bluetape4k/aws/spring/sns/consumer/LegacySnsOperationsFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-sns/operations-legacy/classes",
)

fun registerSpringModulithConsumerFixtureCompile(
    name: String,
    sourceFile: String,
    outputPath: String,
): TaskProvider<out Task> {
    val sourceSetName = name.removePrefix("compile").replaceFirstChar(Char::lowercase)
    val sourceSet: SourceSet = sourceSets.create(sourceSetName)
    tasks.named<JavaCompile>(sourceSet.compileJavaTaskName) {
        options.release.set(25)
    }
    val kotlinCompile = tasks.named<KotlinJvmCompile>(sourceSet.getCompileTaskName("kotlin")) {
        source(file(sourceFile))
        libraries.setFrom(awsSpringModulithConsumerFixtureClasspath)
        destinationDirectory.set(layout.buildDirectory.dir(outputPath))
        compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
        compilerOptions.freeCompilerArgs.add("-jvm-default=enable")
        dependsOn(":bluetape4k-aws-spring-boot:jar")
    }
    return tasks.register(name) {
        description = "Compiles an external Spring Modulith consumer compatibility fixture."
        group = "verification"
        dependsOn(kotlinCompile)
    }
}

val compileAwsSpringModulithConsumerFixture = registerSpringModulithConsumerFixtureCompile(
    name = "compileAwsSpringModulithConsumerFixture",
    sourceFile = "aws-spring-boot/src/consumerFixture/kotlin/io/bluetape4k/aws/spring/modulith/consumer/AwsModulithConsumerFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-modulith/classes",
)

val compileAwsSpringModulithForbiddenConfigurationConstructorFixture = registerSpringModulithConsumerFixtureCompile(
    name = "compileAwsSpringModulithForbiddenConfigurationConstructorFixture",
    sourceFile =
        "aws-spring-boot/src/consumerFixture/kotlin/io/bluetape4k/aws/spring/modulith/consumer/" +
            "AwsModulithForbiddenConfigurationExceptionConstructionFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-modulith/forbidden-configuration/classes",
)

val compileAwsSpringModulithForbiddenDispatchConstructorFixture = registerSpringModulithConsumerFixtureCompile(
    name = "compileAwsSpringModulithForbiddenDispatchConstructorFixture",
    sourceFile =
        "aws-spring-boot/src/consumerFixture/kotlin/io/bluetape4k/aws/spring/modulith/consumer/" +
            "AwsModulithForbiddenDispatchExceptionConstructionFixture.kt",
    outputPath = "consumer-fixtures/aws-spring-modulith/forbidden-dispatch/classes",
)

fun registerBedrockConsumerFixtureCompile(
    name: String,
    sourcePath: String,
    classpath: Configuration,
    outputPath: String,
    moduleJarTask: String,
): TaskProvider<out Task> {
    val sourceSetName = name.removePrefix("compile").replaceFirstChar(Char::lowercase)
    val sourceSet: SourceSet = sourceSets.create(sourceSetName)
    tasks.named<JavaCompile>(sourceSet.compileJavaTaskName) {
        options.release.set(25)
    }
    val kotlinCompile = tasks.named<KotlinJvmCompile>(sourceSet.getCompileTaskName("kotlin")) {
        source(fileTree(sourcePath) { include("**/*Bedrock*.kt") })
        libraries.setFrom(classpath)
        destinationDirectory.set(layout.buildDirectory.dir(outputPath))
        compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
        dependsOn(moduleJarTask)
    }
    return tasks.register(name) {
        description = "Compiles a minimal external Bedrock consumer."
        group = "verification"
        dependsOn(kotlinCompile)
    }
}

fun registerAwsServiceConsumerFixtureCompile(
    name: String,
    sourceFile: String,
    classpath: Configuration,
    outputPath: String,
    moduleJarTask: String,
): TaskProvider<out Task> {
    val sourceSetName = name.removePrefix("compile").replaceFirstChar(Char::lowercase)
    val sourceSet: SourceSet = sourceSets.create(sourceSetName)
    tasks.named<JavaCompile>(sourceSet.compileJavaTaskName) {
        options.release.set(25)
    }
    val kotlinCompile = tasks.named<KotlinJvmCompile>(sourceSet.getCompileTaskName("kotlin")) {
        source(file(sourceFile))
        inputs.property("consumerFixtureOmit", omittedConsumerFixtureService ?: "")
        libraries.setFrom(classpath)
        destinationDirectory.set(layout.buildDirectory.dir(outputPath))
        compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
        dependsOn(moduleJarTask)
    }
    return tasks.register(name) {
        description = "Compiles the AWS Java/Kotlin service consumer fixture matrix locally without emulator or network access."
        group = "verification"
        dependsOn(kotlinCompile)
    }
}

val compileBedrockJavaConsumerFixture = registerBedrockConsumerFixtureCompile(
    "compileBedrockJavaConsumerFixture",
    "aws-java/src/consumerFixture/kotlin",
    bedrockJavaConsumerFixtureClasspath,
    "consumer-fixtures/aws-java-bedrock/classes",
    ":bluetape4k-aws-java:jar",
)
val compileBedrockKotlinConsumerFixture = registerBedrockConsumerFixtureCompile(
    "compileBedrockKotlinConsumerFixture",
    "aws-kotlin/src/consumerFixture/kotlin",
    bedrockKotlinConsumerFixtureClasspath,
    "consumer-fixtures/aws-kotlin-bedrock/classes",
    ":bluetape4k-aws-kotlin:jar",
)

val compileAwsJavaServiceConsumerFixture = registerAwsServiceConsumerFixtureCompile(
    "compileAwsJavaServiceConsumerFixture",
    "aws-java/src/consumerFixture/kotlin/io/bluetape4k/aws/consumer/JavaServiceConsumerFixture.kt",
    awsJavaServiceConsumerFixtureClasspath,
    "consumer-fixtures/aws-java-services/classes",
    ":bluetape4k-aws-java:jar",
)
val compileAwsKotlinServiceConsumerFixture = registerAwsServiceConsumerFixtureCompile(
    "compileAwsKotlinServiceConsumerFixture",
    "aws-kotlin/src/consumerFixture/kotlin/io/bluetape4k/aws/kotlin/consumer/KotlinServiceConsumerFixture.kt",
    awsKotlinServiceConsumerFixtureClasspath,
    "consumer-fixtures/aws-kotlin-services/classes",
    ":bluetape4k-aws-kotlin:jar",
)

val issue707LegacyFixtureRoot = layout.projectDirectory.dir("docs/superpowers/fixtures/issue-707")
val issue707PreChangeStubRoot = layout.projectDirectory.dir("src/abi-fixtures/issue-707-s3-access-grants-pre-change")
val issue707PreChangeJarDirectory = layout.buildDirectory.dir("consumer-fixtures/issue-707/pre-change-jars")
val issue707SpringPreChangeStubClasses = layout.buildDirectory.dir("consumer-fixtures/issue-707/pre-change-spring-stub-classes")
val issue707KtorPreChangeStubClasses = layout.buildDirectory.dir("consumer-fixtures/issue-707/pre-change-ktor-stub-classes")
val issue707SpringLegacyClasses = layout.buildDirectory.dir("consumer-fixtures/issue-707/spring/classes")
val issue707KtorLegacyClasses = layout.buildDirectory.dir("consumer-fixtures/issue-707/ktor/classes")

val compileIssue707SpringPreChangeStubs = tasks.register<JavaCompile>("compileIssue707SpringPreChangeStubs") {
    description = "Compiles the frozen pre-change Spring Access Grants API surface without the production JAR."
    group = "verification"
    source(fileTree(issue707PreChangeStubRoot.dir("spring")) { include("**/*.java") })
    classpath = issue707SpringLegacyDependencies
    destinationDirectory.set(issue707SpringPreChangeStubClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val compileIssue707KtorPreChangeStubs = tasks.register<JavaCompile>("compileIssue707KtorPreChangeStubs") {
    description = "Compiles the frozen pre-change Ktor Access Grants API surface without the production JAR."
    group = "verification"
    source(fileTree(issue707PreChangeStubRoot.dir("ktor")) { include("**/*.java") })
    classpath = issue707KtorLegacyDependencies
    destinationDirectory.set(issue707KtorPreChangeStubClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val packageIssue707SpringPreChangeJar = tasks.register<Jar>("packageIssue707SpringPreChangeJar") {
    description = "Packages the frozen pre-change Spring Access Grants API surface for the legacy consumer fixture."
    group = "verification"
    dependsOn(compileIssue707SpringPreChangeStubs)
    from(issue707SpringPreChangeStubClasses)
    archiveFileName.set("bluetape4k-aws-spring-boot-pre-change.jar")
    destinationDirectory.set(issue707PreChangeJarDirectory)
}

val packageIssue707KtorPreChangeJar = tasks.register<Jar>("packageIssue707KtorPreChangeJar") {
    description = "Packages the frozen pre-change Ktor Access Grants API surface for the legacy consumer fixture."
    group = "verification"
    dependsOn(compileIssue707KtorPreChangeStubs)
    from(issue707KtorPreChangeStubClasses)
    archiveFileName.set("bluetape4k-aws-ktor-pre-change.jar")
    destinationDirectory.set(issue707PreChangeJarDirectory)
}

val issue707SpringLegacyFixtureSourceSet = sourceSets.create("issue707SpringLegacyFixture")
tasks.named<JavaCompile>(issue707SpringLegacyFixtureSourceSet.compileJavaTaskName) {
    options.release.set(25)
}
val compileIssue707SpringLegacyFixture = tasks.named<KotlinJvmCompile>(
    issue707SpringLegacyFixtureSourceSet.getCompileTaskName("kotlin"),
) {
    source(fileTree(issue707LegacyFixtureRoot.dir("spring")) { include("*.kt") })
    libraries.setFrom(
        fileTree(issue707PreChangeJarDirectory) { include("bluetape4k-aws-spring-boot-*.jar") },
        issue707SpringLegacyDependencies,
    )
    destinationDirectory.set(issue707SpringLegacyClasses)
    compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
    compilerOptions.freeCompilerArgs.add("-jvm-default=enable")
}

val issue707KtorLegacyFixtureSourceSet = sourceSets.create("issue707KtorLegacyFixture")
tasks.named<JavaCompile>(issue707KtorLegacyFixtureSourceSet.compileJavaTaskName) {
    options.release.set(25)
}
val compileIssue707KtorLegacyFixture = tasks.named<KotlinJvmCompile>(
    issue707KtorLegacyFixtureSourceSet.getCompileTaskName("kotlin"),
) {
    source(fileTree(issue707LegacyFixtureRoot.dir("ktor")) { include("*.kt") })
    libraries.setFrom(
        fileTree(issue707PreChangeJarDirectory) { include("bluetape4k-aws-ktor-*.jar") },
        issue707KtorLegacyDependencies,
    )
    destinationDirectory.set(issue707KtorLegacyClasses)
    compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
    compilerOptions.freeCompilerArgs.add("-jvm-default=enable")
}

val verifyIssue707AccessGrantsPreChangeJars = tasks.register<VerifyIssue707AccessGrantsPreChangeJarsTask>(
    "verifyIssue707AccessGrantsPreChangeJars",
) {
    description = "Verifies the Issue #707 frozen pre-change API JARs contain no new management methods."
    group = "verification"
    dependsOn(packageIssue707SpringPreChangeJar, packageIssue707KtorPreChangeJar)
    jarDirectory.set(issue707PreChangeJarDirectory)
}

compileIssue707SpringLegacyFixture.configure {
    dependsOn(verifyIssue707AccessGrantsPreChangeJars)
}
compileIssue707KtorLegacyFixture.configure {
    dependsOn(verifyIssue707AccessGrantsPreChangeJars)
}

val compileIssue707AccessGrantsLegacyFixtures = tasks.register("compileIssue707AccessGrantsLegacyFixtures") {
    description = "Compiles the pre-change Issue #707 Access Grants consumers against isolated module JARs."
    group = "verification"
    dependsOn(
        verifyIssue707AccessGrantsPreChangeJars,
        compileIssue707SpringLegacyFixture,
        compileIssue707KtorLegacyFixture,
    )
}

val runIssue707AccessGrantsLegacyFixtures = tasks.register<VerifyIssue707AccessGrantsLegacyBytecodeTask>(
    "runIssue707AccessGrantsLegacyFixtures",
) {
    description = "Runs pre-change Issue #707 Access Grants consumers against current module JARs."
    group = "verification"
    dependsOn(
        compileIssue707AccessGrantsLegacyFixtures,
        ":bluetape4k-aws-spring-boot:jar",
        ":bluetape4k-aws-ktor:jar",
    )
    springClasses.set(issue707SpringLegacyClasses)
    ktorClasses.set(issue707KtorLegacyClasses)
    springProductionJars.set(layout.projectDirectory.dir("aws-spring-boot/build/libs"))
    ktorProductionJars.set(layout.projectDirectory.dir("aws-ktor/build/libs"))
    springDependencies.from(issue707SpringLegacyDependencies)
    ktorDependencies.from(issue707KtorLegacyDependencies)
}

val verifyIssue707AccessGrantsLegacyBytecode = tasks.register("verifyIssue707AccessGrantsLegacyBytecode") {
    description = "Verifies pre-change Issue #707 Access Grants consumers against additive post-change APIs."
    group = "verification"
    dependsOn(compileIssue707AccessGrantsLegacyFixtures, runIssue707AccessGrantsLegacyFixtures)
}

val kinesisDryRunFixtureRoot = layout.projectDirectory.dir("src/abi-fixtures/kinesis-dry-run-pre-change")
val kinesisDryRunStubClasses = layout.buildDirectory.dir("consumer-fixtures/kinesis-dry-run/stub-classes")
val kinesisDryRunConsumerClasses = layout.buildDirectory.dir("consumer-fixtures/kinesis-dry-run/consumer-classes")
val awsKotlinProductionJar = layout.projectDirectory.file(
    "aws-kotlin/build/libs/bluetape4k-aws-kotlin-${baseVersion + snapshotVersion}.jar",
)

val verifyKinesisDryRunFixtureIntegrity = tasks.register<VerifyKinesisDryRunFixtureIntegrityTask>(
    "verifyKinesisDryRunFixtureIntegrity",
) {
    description = "Fails closed when the frozen pre-change Kinesis ABI fixture drifts."
    group = "verification"
    fixtureRoot.set(kinesisDryRunFixtureRoot)
    fixtureFiles.from(
        fileTree(kinesisDryRunFixtureRoot) {
            include("*.javap.txt")
            include("stub/**/*.java")
        },
    )
    expectedSha256.set(
        mapOf(
            "get-shard-iterator.javap.txt" to "04fd9a7f6a23a9047c5b478cb02a1ad771bd2e80c7dde108e9c82e6a47ad6352",
            "kinesis-client-extensions.javap.txt" to "4b65d04ce34c9c3facd02fafcd27a87c3652472300043391dd2e62b1713a9f21",
            "put-record.javap.txt" to "c90e637ccec342d3fa3e22ddc3d04f902bf91d01994df1ad34908e6a0f6a5392",
            "stub/io/bluetape4k/aws/kotlin/kinesis/KinesisClientExtensionsKt.java" to
                "0aa1107bbe117de09b39658a9d428bf9a3225325b2b6f1a57dfbe507f9c56d94",
            "stub/io/bluetape4k/aws/kotlin/kinesis/model/GetShardIteratorKt.java" to
                "82ea01abd702e78c3bad9822d88c7767b5cf75b5e7c85f923316849cfba25fc0",
            "stub/io/bluetape4k/aws/kotlin/kinesis/model/PutRecordKt.java" to
                "79a4459e26d8b7ada73360fae42dd939d88542bb29dbf67f190e50c9a6a9faaf",
        ),
    )
    reportFile.set(layout.buildDirectory.file("reports/abi/issue-620/kinesis-dry-run-fixture-integrity.json"))
}

val verifyKinesisDryRunLegacyStubClasspath = tasks.register<VerifyKinesisLegacyClasspathTask>(
    "verifyKinesisDryRunLegacyStubClasspath",
) {
    description = "Verifies the isolated Kinesis stub compiler classpath excludes the production JAR."
    group = "verification"
    classpath.from(kinesisDryRunLegacyDependencies)
    forbiddenJarPath.set(awsKotlinProductionJar.asFile.absolutePath)
    requireProductionJar.set(false)
}

val verifyKinesisDryRunLegacyConsumerClasspath = tasks.register<VerifyKinesisLegacyClasspathTask>(
    "verifyKinesisDryRunLegacyConsumerClasspath",
) {
    description = "Verifies the isolated Kinesis consumer compiler classpath uses pre-change stubs."
    group = "verification"
    classpath.from(files(kinesisDryRunStubClasses) + kinesisDryRunLegacyDependencies)
    forbiddenJarPath.set(awsKotlinProductionJar.asFile.absolutePath)
    requiredStubOutput.set(kinesisDryRunStubClasses)
    requireProductionJar.set(false)
    dependsOn("compileKinesisDryRunLegacyStubs")
}

val verifyKinesisDryRunLegacyRuntimeClasspath = tasks.register<VerifyKinesisLegacyClasspathTask>(
    "verifyKinesisDryRunLegacyRuntimeClasspath",
) {
    description = "Verifies the isolated Kinesis runtime classpath links the production JAR without stubs."
    group = "verification"
    classpath.from(files(kinesisDryRunConsumerClasses, awsKotlinProductionJar) + kinesisDryRunLegacyDependencies)
    forbiddenJarPath.set(awsKotlinProductionJar.asFile.absolutePath)
    forbiddenStubOutput.set(kinesisDryRunStubClasses)
    requireProductionJar.set(true)
    dependsOn("compileKinesisDryRunLegacyConsumer", ":bluetape4k-aws-kotlin:jar")
}

val compileKinesisDryRunLegacyStubs = tasks.register<JavaCompile>("compileKinesisDryRunLegacyStubs") {
    description = "Compiles the pre-change Kinesis JVM surface without the production JAR."
    group = "verification"
    dependsOn(verifyKinesisDryRunFixtureIntegrity)
    dependsOn(verifyKinesisDryRunLegacyStubClasspath)
    source(fileTree(kinesisDryRunFixtureRoot.dir("stub")) { include("**/*.java") })
    classpath = kinesisDryRunLegacyDependencies
    destinationDirectory.set(kinesisDryRunStubClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val compileKinesisDryRunLegacyConsumer = tasks.register<JavaCompile>("compileKinesisDryRunLegacyConsumer") {
    description = "Compiles a legacy Kinesis consumer against stubs instead of the production JAR."
    group = "verification"
    dependsOn(compileKinesisDryRunLegacyStubs)
    dependsOn(verifyKinesisDryRunLegacyConsumerClasspath)
    source(fileTree(kinesisDryRunFixtureRoot.dir("consumer")) { include("**/*.java") })
    classpath = files(kinesisDryRunStubClasses) + kinesisDryRunLegacyDependencies
    destinationDirectory.set(kinesisDryRunConsumerClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val verifyKinesisDryRunAdditiveAbi = tasks.register<VerifyAdditiveKinesisAbiTask>(
    "verifyKinesisDryRunAdditiveAbi",
) {
    description = "Verifies all 12 pre-change Kinesis JVM methods remain in the production JAR."
    group = "verification"
    dependsOn(verifyKinesisDryRunFixtureIntegrity, ":bluetape4k-aws-kotlin:jar")
    productionJar.set(awsKotlinProductionJar)
    baselineFiles.from(
        kinesisDryRunFixtureRoot.file("kinesis-client-extensions.javap.txt"),
        kinesisDryRunFixtureRoot.file("put-record.javap.txt"),
        kinesisDryRunFixtureRoot.file("get-shard-iterator.javap.txt"),
    )
    reportFile.set(layout.buildDirectory.file("reports/abi/issue-620/kinesis-dry-run-additive.json"))
}

val verifyKinesisDryRunLegacyInvocations = tasks.register<VerifyKinesisDryRunLegacyInvocationsTask>("verifyKinesisDryRunLegacyInvocations") {
    description = "Verifies the isolated legacy consumer references all 12 exact pre-change JVM descriptors."
    group = "verification"
    dependsOn(compileKinesisDryRunLegacyConsumer)
    baselineFiles.from(
        kinesisDryRunFixtureRoot.file("kinesis-client-extensions.javap.txt"),
        kinesisDryRunFixtureRoot.file("put-record.javap.txt"),
        kinesisDryRunFixtureRoot.file("get-shard-iterator.javap.txt"),
    )
    consumerClasses.set(kinesisDryRunConsumerClasses)
}

val runKinesisDryRunLegacyConsumer = tasks.register<JavaExec>("runKinesisDryRunLegacyConsumer") {
    description = "Links and runs the isolated pre-change Kinesis consumer against the production JAR."
    group = "verification"
    dependsOn(compileKinesisDryRunLegacyConsumer, ":bluetape4k-aws-kotlin:jar")
    dependsOn(verifyKinesisDryRunLegacyRuntimeClasspath)
    mainClass.set("io.bluetape4k.aws.kotlin.kinesis.KinesisDryRunLegacyConsumer")
    classpath = files(kinesisDryRunConsumerClasses, awsKotlinProductionJar) + kinesisDryRunLegacyDependencies
}

val awsJavaLegacyRequestFixtureRoot = layout.projectDirectory.dir("src/abi-fixtures/aws-java-request-pre-change")
val awsJavaLegacyRequestStubClasses = layout.buildDirectory.dir("consumer-fixtures/aws-java-request/stub-classes")
val awsJavaLegacyRequestConsumerClasses = layout.buildDirectory.dir("consumer-fixtures/aws-java-request/consumer-classes")
val awsJavaProductionJar = layout.projectDirectory.file(
    "aws-java/build/libs/bluetape4k-aws-java-${baseVersion + snapshotVersion}.jar",
)

val compileAwsJavaLegacyRequestStubs = tasks.register<JavaCompile>("compileAwsJavaLegacyRequestStubs") {
    description = "Compiles the pre-change aws-java request-helper JVM surface without the production JAR."
    group = "verification"
    source(fileTree(awsJavaLegacyRequestFixtureRoot.dir("stub")) { include("**/*.java") })
    classpath = awsJavaLegacyRequestDependencies
    destinationDirectory.set(awsJavaLegacyRequestStubClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val compileAwsJavaLegacyRequestConsumer = tasks.register<JavaCompile>("compileAwsJavaLegacyRequestConsumer") {
    description = "Compiles a pre-change aws-java request-helper consumer against isolated stubs."
    group = "verification"
    dependsOn(compileAwsJavaLegacyRequestStubs)
    source(fileTree(awsJavaLegacyRequestFixtureRoot.dir("consumer")) { include("**/*.java") })
    classpath = files(awsJavaLegacyRequestStubClasses) + awsJavaLegacyRequestDependencies
    destinationDirectory.set(awsJavaLegacyRequestConsumerClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val verifyAwsJavaLegacyRequestInvocations = tasks.register<VerifyAwsJavaLegacyRequestInvocationsTask>(
    "verifyAwsJavaLegacyRequestInvocations",
) {
    description = "Verifies all pre-change aws-java request-helper JVM descriptors in the compiled consumer."
    group = "verification"
    dependsOn(compileAwsJavaLegacyRequestConsumer)
    baselineFile.set(awsJavaLegacyRequestFixtureRoot.file("legacy-methods.txt"))
    consumerClasses.set(awsJavaLegacyRequestConsumerClasses)
    consumerClassName.set("io.bluetape4k.aws.consumer.LegacyAwsJavaRequestConsumer")
    expectedBaselineSha256.set("2f2c020fe62648cf130b6ece5bf40dba62db6e9f4e14549500c8819fa42c8bca")
    expectedReferenceCount.set(13)
}

val runAwsJavaLegacyRequestConsumer = tasks.register<JavaExec>("runAwsJavaLegacyRequestConsumer") {
    description = "Links the pre-change aws-java request-helper consumer against the current production JAR."
    group = "verification"
    dependsOn(compileAwsJavaLegacyRequestConsumer, ":bluetape4k-aws-java:jar")
    mainClass.set("io.bluetape4k.aws.consumer.LegacyAwsJavaRequestConsumer")
    classpath = files(awsJavaLegacyRequestConsumerClasses, awsJavaProductionJar) + awsJavaLegacyRequestDependencies
}

val awsJavaSfnInlineEvolutionFixtureRoot =
    layout.projectDirectory.dir("src/abi-fixtures/aws-java-sfn-inline-pre-change")
val awsJavaSfnInlineEvolutionStubClasses =
    layout.buildDirectory.dir("consumer-fixtures/aws-java-sfn-inline/stub-classes")
val awsJavaSfnInlineEvolutionConsumerClasses =
    layout.buildDirectory.dir("consumer-fixtures/aws-java-sfn-inline/consumer-classes")

val compileAwsJavaSfnInlineEvolutionStubs = tasks.register<JavaCompile>("compileAwsJavaSfnInlineEvolutionStubs") {
    description = "Compiles the pre-change SFN helper JVM surface without the production JAR."
    group = "verification"
    source(fileTree(awsJavaSfnInlineEvolutionFixtureRoot.dir("stub")) { include("**/*.java") })
    classpath = awsJavaSfnInlineEvolutionDependencies
    destinationDirectory.set(awsJavaSfnInlineEvolutionStubClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val compileAwsJavaSfnInlineEvolutionConsumer = tasks.register<JavaCompile>("compileAwsJavaSfnInlineEvolutionConsumer") {
    description = "Compiles an inline SFN consumer against the pre-change helper stubs."
    group = "verification"
    dependsOn(compileAwsJavaSfnInlineEvolutionStubs)
    source(fileTree(awsJavaSfnInlineEvolutionFixtureRoot.dir("consumer")) { include("**/*.java") })
    classpath = files(awsJavaSfnInlineEvolutionStubClasses) + awsJavaSfnInlineEvolutionDependencies
    destinationDirectory.set(awsJavaSfnInlineEvolutionConsumerClasses)
    options.release.set(25)
    options.encoding = "UTF-8"
}

val verifyAwsJavaSfnInlineEvolutionInvocations = tasks.register<VerifyAwsJavaLegacyRequestInvocationsTask>(
    "verifyAwsJavaSfnInlineEvolutionInvocations",
) {
    description = "Verifies the old inline SFN helper descriptors in the compiled consumer."
    group = "verification"
    dependsOn(compileAwsJavaSfnInlineEvolutionConsumer)
    baselineFile.set(awsJavaSfnInlineEvolutionFixtureRoot.file("legacy-methods.txt"))
    consumerClasses.set(awsJavaSfnInlineEvolutionConsumerClasses)
    consumerClassName.set("io.bluetape4k.aws.consumer.SfnInlineEvolutionConsumer")
    expectedBaselineSha256.set("0c4265797e4d019238a1d6f88eca1dd7cb06368bbb61b06bd6388f99cba6eeb1")
    expectedReferenceCount.set(2)
}

val runAwsJavaSfnInlineEvolutionConsumer = tasks.register<JavaExec>("runAwsJavaSfnInlineEvolutionConsumer") {
    description = "Links an old inline SFN consumer against the current production JAR."
    group = "verification"
    dependsOn(compileAwsJavaSfnInlineEvolutionConsumer, ":bluetape4k-aws-java:jar")
    mainClass.set("io.bluetape4k.aws.consumer.SfnInlineEvolutionConsumer")
    classpath = files(awsJavaSfnInlineEvolutionConsumerClasses, awsJavaProductionJar) +
        awsJavaSfnInlineEvolutionDependencies
}

val awsKotlinS3TablesInlineEvolutionFixtureRoot =
    layout.projectDirectory.dir("src/abi-fixtures/aws-kotlin-s3tables-inline-pre-change")
val awsKotlinS3TablesInlineEvolutionStubClasses =
    layout.buildDirectory.dir("consumer-fixtures/aws-kotlin-s3tables-inline/stub-classes")
val awsKotlinS3TablesInlineEvolutionConsumerClasses =
    layout.buildDirectory.dir("consumer-fixtures/aws-kotlin-s3tables-inline/consumer-classes")

val compileAwsKotlinS3TablesInlineEvolutionStubs =
    tasks.register<JavaCompile>("compileAwsKotlinS3TablesInlineEvolutionStubs") {
        description = "Compiles the pre-change S3 Tables helper JVM surface without the production JAR."
        group = "verification"
        source(fileTree(awsKotlinS3TablesInlineEvolutionFixtureRoot.dir("stub")) { include("**/*.java") })
        classpath = awsKotlinS3TablesInlineEvolutionDependencies
        destinationDirectory.set(awsKotlinS3TablesInlineEvolutionStubClasses)
        options.release.set(25)
        options.encoding = "UTF-8"
    }

val compileAwsKotlinS3TablesInlineEvolutionConsumer =
    tasks.register<JavaCompile>("compileAwsKotlinS3TablesInlineEvolutionConsumer") {
        description = "Compiles an inline S3 Tables consumer against the pre-change helper stubs."
        group = "verification"
        dependsOn(compileAwsKotlinS3TablesInlineEvolutionStubs)
        source(fileTree(awsKotlinS3TablesInlineEvolutionFixtureRoot.dir("consumer")) { include("**/*.java") })
        classpath = files(awsKotlinS3TablesInlineEvolutionStubClasses) +
            awsKotlinS3TablesInlineEvolutionDependencies
        destinationDirectory.set(awsKotlinS3TablesInlineEvolutionConsumerClasses)
        options.release.set(25)
        options.encoding = "UTF-8"
    }

val verifyAwsKotlinS3TablesInlineEvolutionInvocations =
    tasks.register<VerifyAwsJavaLegacyRequestInvocationsTask>("verifyAwsKotlinS3TablesInlineEvolutionInvocations") {
        description = "Verifies old inline S3 Tables helper descriptors in the compiled consumer."
        group = "verification"
        dependsOn(compileAwsKotlinS3TablesInlineEvolutionConsumer)
        baselineFile.set(awsKotlinS3TablesInlineEvolutionFixtureRoot.file("legacy-methods.txt"))
        consumerClasses.set(awsKotlinS3TablesInlineEvolutionConsumerClasses)
        consumerClassName.set("io.bluetape4k.aws.consumer.S3TablesInlineEvolutionConsumer")
        expectedBaselineSha256.set("c8c7f9a1f0df7984ce062f5d5f7bf32499ffc84c34a2d418d5b91a88ae594265")
        expectedReferenceCount.set(7)
    }

val runAwsKotlinS3TablesInlineEvolutionConsumer =
    tasks.register<JavaExec>("runAwsKotlinS3TablesInlineEvolutionConsumer") {
        description = "Links an old inline S3 Tables consumer against the current production JAR."
        group = "verification"
        dependsOn(compileAwsKotlinS3TablesInlineEvolutionConsumer, ":bluetape4k-aws-kotlin:jar")
        mainClass.set("io.bluetape4k.aws.consumer.S3TablesInlineEvolutionConsumer")
        classpath = files(awsKotlinS3TablesInlineEvolutionConsumerClasses, awsKotlinProductionJar) +
            awsKotlinS3TablesInlineEvolutionDependencies
    }

val verifyAwsConsumerFixturePublication = tasks.register("verifyAwsConsumerFixturePublication") {
    description = "Verifies AWS service SDKs remain compileOnly in generated Java/Kotlin publication metadata."
    group = "verification"
    dependsOn(
        ":bluetape4k-aws-java:generatePomFileForBluetapeAwsPublication",
        ":bluetape4k-aws-java:generateMetadataFileForBluetapeAwsPublication",
        ":bluetape4k-aws-kotlin:generatePomFileForBluetapeAwsPublication",
        ":bluetape4k-aws-kotlin:generateMetadataFileForBluetapeAwsPublication",
    )
    doLast {
        val publicationFiles = listOf(
            file("aws-java/build/publications/BluetapeAws/pom-default.xml"),
            file("aws-java/build/publications/BluetapeAws/module.json"),
            file("aws-kotlin/build/publications/BluetapeAws/pom-default.xml"),
            file("aws-kotlin/build/publications/BluetapeAws/module.json"),
        )
        val forbiddenDependencies = listOf(
            "software.amazon.awssdk" to listOf(
                "s3",
                "s3tables",
                "dynamodb-enhanced",
                "sns",
                "sqs",
                "kms",
                "ses",
                "cloudwatch",
                "kinesis",
                "scheduler",
                "sfn",
                "lambda",
                "sts",
            ),
            "aws.sdk.kotlin" to listOf(
                "s3",
                "s3tables",
                "dynamodb",
                "sns",
                "sqs",
                "kms",
                "ses",
                "cloudwatch",
                "kinesis",
                "scheduler",
                "sfn",
                "lambda",
                "sts",
            ),
        )

        fun containsPublishedDependency(text: String, group: String, module: String): Boolean {
            val pomDependencies = text
                .substringAfter("</dependencyManagement>", "")
                .substringAfter("<dependencies>", "")
                .substringBefore("</dependencies>", "")
            val pomPattern = Regex(
                "<groupId>${Regex.escape(group)}</groupId>\\s*<artifactId>${Regex.escape(module)}</artifactId>",
            )
            if (pomPattern.containsMatchIn(pomDependencies)) {
                return true
            }

            val metadataDependencyArrays = Regex(
                "\\\"dependencies\\\"\\s*:\\s*\\[(.*?)]",
                setOf(RegexOption.DOT_MATCHES_ALL),
            ).findAll(text).map { it.groupValues[1] }
            val metadataPattern = Regex(
                "\\\"group\\\"\\s*:\\s*\\\"${Regex.escape(group)}\\\"\\s*,\\s*\\\"module\\\"\\s*:\\s*\\\"${Regex.escape(module)}\\\"",
            )
            return metadataDependencyArrays.any(metadataPattern::containsMatchIn)
        }

        publicationFiles.forEach { publicationFile ->
            require(publicationFile.isFile) {
                "Publication metadata was not generated: ${publicationFile.path}"
            }
        }
        val leaks = publicationFiles.flatMap { publicationFile ->
            val text = publicationFile.readText()
            forbiddenDependencies.flatMap { (group, modules) ->
                modules.filter { module -> containsPublishedDependency(text, group, module) }
                    .map { module -> "${publicationFile.path}:$group:$module" }
            }
        }
        require(leaks.isEmpty()) {
            "AWS service SDKs must remain compileOnly, but publication metadata contains: ${leaks.joinToString()}"
        }
    }
}

data class LegacyAbiFixture(
    val taskName: String,
    val modulePath: String,
    val moduleDirectory: String,
    val className: String,
    val sourcePath: String,
    val fixturePath: String,
    val classEntry: String,
)

fun registerLegacyAbiVerification(
    fixture: LegacyAbiFixture,
    taskName: String = fixture.taskName,
    enforceImplementationBaseline: Boolean = false,
): TaskProvider<VerifyLegacyAbiTask> =
    tasks.register<VerifyLegacyAbiTask>(taskName) {
        description = "Verifies the Issue #455 legacy ABI fixture for ${fixture.className}."
        group = "verification"
        dependsOn("${fixture.modulePath}:jar")
        moduleDirectory.set(fixture.moduleDirectory)
        className.set(fixture.className)
        classEntry.set(fixture.classEntry)
        fixturePath.set(fixture.fixturePath)
        repositoryDirectory.set(layout.projectDirectory)
        sourceFile.set(layout.projectDirectory.file(fixture.sourcePath))
        fixtureDirectory.set(layout.projectDirectory.dir(fixture.fixturePath))
        this.enforceImplementationBaseline.set(enforceImplementationBaseline)
        reportFile.set(layout.buildDirectory.file("reports/abi/issue-455/$taskName.json"))
    }

val verifySqsExtendedLegacyAbi = registerLegacyAbiVerification(
    LegacyAbiFixture(
        taskName = "verifySqsExtendedLegacyAbi",
        modulePath = ":bluetape4k-aws-spring-boot",
        moduleDirectory = "aws-spring-boot",
        className = "io.bluetape4k.aws.spring.sqs.SqsOperations",
        sourcePath = "aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/sqs/SqsOperations.kt",
        fixturePath = "src/abi-fixtures/sqs-pre-change",
        classEntry = "io/bluetape4k/aws/spring/sqs/SqsOperations.class",
    ),
)
val verifyS3ExtendedLegacyAbi = registerLegacyAbiVerification(
    LegacyAbiFixture(
        taskName = "verifyS3ExtendedLegacyAbi",
        modulePath = ":bluetape4k-aws-spring-boot",
        moduleDirectory = "aws-spring-boot",
        className = "io.bluetape4k.aws.spring.s3.S3Operations",
        sourcePath = "aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/S3Operations.kt",
        fixturePath = "src/abi-fixtures/s3-pre-change",
        classEntry = "io/bluetape4k/aws/spring/s3/S3Operations.class",
    ),
)

val verifySqsLegacyImplementationBaseline = registerLegacyAbiVerification(
    LegacyAbiFixture(
        taskName = "verifySqsExtendedLegacyAbi",
        modulePath = ":bluetape4k-aws-spring-boot",
        moduleDirectory = "aws-spring-boot",
        className = "io.bluetape4k.aws.spring.sqs.SqsOperations",
        sourcePath = "aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/sqs/SqsOperations.kt",
        fixturePath = "src/abi-fixtures/sqs-pre-change",
        classEntry = "io/bluetape4k/aws/spring/sqs/SqsOperations.class",
    ),
    taskName = "verifySqsLegacyImplementationBaseline",
    enforceImplementationBaseline = true,
)
val verifyS3LegacyImplementationBaseline = registerLegacyAbiVerification(
    LegacyAbiFixture(
        taskName = "verifyS3ExtendedLegacyAbi",
        modulePath = ":bluetape4k-aws-spring-boot",
        moduleDirectory = "aws-spring-boot",
        className = "io.bluetape4k.aws.spring.s3.S3Operations",
        sourcePath = "aws-spring-boot/src/main/kotlin/io/bluetape4k/aws/spring/s3/S3Operations.kt",
        fixturePath = "src/abi-fixtures/s3-pre-change",
        classEntry = "io/bluetape4k/aws/spring/s3/S3Operations.class",
    ),
    taskName = "verifyS3LegacyImplementationBaseline",
    enforceImplementationBaseline = true,
)

val implementationBaselineCheck = tasks.register("implementationBaselineCheck") {
    description = "Audits source and bytecode implementation baselines separately from the public ABI gate."
    group = "verification"
    dependsOn(verifySqsLegacyImplementationBaseline, verifyS3LegacyImplementationBaseline)
}

val compatibilityCheck = tasks.register<WriteCompatibilityReportTask>("compatibilityCheck") {
    description = "Runs the public ABI, legacy consumer, and optional SDK compatibility gate."
    group = "verification"
    checks.set(
        listOf(
            "verifySqsExtendedLegacyAbi",
            "verifyS3ExtendedLegacyAbi",
            ":bluetape4k-aws-spring-boot:compatibilityTest",
            "compileSqsOperationsLegacyConsumerFixture",
            "compileSqsPropertiesLegacyConsumerFixture",
            "compileSqsListenerAnnotationLegacyConsumerFixture",
            "compileSqsListenerInterceptorLegacyConsumerFixture",
            "compileSqsBatchConsumerFixture",
            "compileSnsOperationsLegacyConsumerFixture",
            "compileAwsSpringModulithConsumerFixture",
            "verifyKinesisDryRunAdditiveAbi",
            "verifyKinesisDryRunFixtureIntegrity",
            "verifyKinesisDryRunLegacyInvocations",
            "runKinesisDryRunLegacyConsumer",
            "verifyAwsJavaLegacyRequestInvocations",
            "runAwsJavaLegacyRequestConsumer",
            "verifyAwsJavaSfnInlineEvolutionInvocations",
            "runAwsJavaSfnInlineEvolutionConsumer",
            "verifyAwsKotlinS3TablesInlineEvolutionInvocations",
            "runAwsKotlinS3TablesInlineEvolutionConsumer",
            "compileAwsKotlinServiceConsumerFixture",
            "verifyIssue707AccessGrantsLegacyBytecode",
        ),
    )
    dependsOn(
        verifySqsExtendedLegacyAbi,
        verifyS3ExtendedLegacyAbi,
        ":bluetape4k-aws-spring-boot:compatibilityTest",
        compileSqsOperationsLegacyConsumerFixture,
        compileSqsPropertiesLegacyConsumerFixture,
        compileSqsListenerAnnotationLegacyConsumerFixture,
        compileSqsListenerInterceptorLegacyConsumerFixture,
        compileSqsBatchConsumerFixture,
        compileSnsOperationsLegacyConsumerFixture,
        compileAwsSpringModulithConsumerFixture,
        verifyKinesisDryRunAdditiveAbi,
        verifyKinesisDryRunFixtureIntegrity,
        verifyKinesisDryRunLegacyInvocations,
        runKinesisDryRunLegacyConsumer,
        verifyAwsJavaLegacyRequestInvocations,
        runAwsJavaLegacyRequestConsumer,
        verifyAwsJavaSfnInlineEvolutionInvocations,
        runAwsJavaSfnInlineEvolutionConsumer,
        verifyAwsKotlinS3TablesInlineEvolutionInvocations,
        runAwsKotlinS3TablesInlineEvolutionConsumer,
        compileAwsKotlinServiceConsumerFixture,
        verifyIssue707AccessGrantsLegacyBytecode,
    )
    reportFile.set(layout.buildDirectory.file("reports/compatibility/compatibility-check.json"))
}

tasks.named("check") {
    dependsOn(compileAwsKtorSqsConsumerFixture)
    dependsOn(compileBedrockJavaConsumerFixture)
    dependsOn(compileBedrockKotlinConsumerFixture)
    dependsOn(compileAwsJavaServiceConsumerFixture)
    dependsOn(compileAwsKotlinServiceConsumerFixture)
    dependsOn(verifyAwsConsumerFixturePublication)
    dependsOn(compatibilityCheck)
}

allprojects {
    group = projectGroup
    version = baseVersion + snapshotVersion

    repositories {
        mavenCentral()
        maven {
            name = "central-snapshots"
            url = uri("https://central.sonatype.com/repository/maven-snapshots/")
        }
    }
    // Recheck SNAPSHOT metadata on every resolution; stale API snapshots break CI after publication.
    configurations.all {
        resolutionStrategy.cacheChangingModulesFor(0, TimeUnit.SECONDS)
    }
}

subprojects {
    val javaCompatibilityVersion = 25
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(javaCompatibilityVersion)
    }
    if (!path.contains("examples")) {
        apply(plugin = "com.gradleup.nmcp")
    }

    configurations.matching { it.name.startsWith("nmcp") }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlinx" && requested.name.startsWith("kotlinx-serialization")) {
                useVersion("1.9.0")
                because("nmcp runtime compatibility")
            }
        }
    }

    plugins.withId("com.gradleup.nmcp") {
        extensions.configure<NmcpExtension>("nmcp") {
            publishAllPublicationsToCentralPortal {
                username.set(centralUser)
                password.set(centralPassword)
                publishingType.set("AUTOMATIC")
                uploadSnapshotsParallelism.set(centralSnapshotsParallelism)
            }
        }
    }
}

subprojects {
    if (shouldApplyNative && name.startsWith("aws-spring-boot-") && name.endsWith("-examples")) {
        pluginManager.withPlugin("org.springframework.boot") {
            pluginManager.apply("org.graalvm.buildtools.native")
        }
    }

    // BOM 모듈은 java-platform 플러그인을 사용하므로 Java/Kotlin 설정을 건너뜁니다.
    if (name == "bluetape4k-aws-bom") return@subprojects

    apply {
        plugin<JavaLibraryPlugin>()
        plugin("org.jetbrains.kotlin.jvm")
        plugin("org.jetbrains.kotlinx.atomicfu")
        plugin("maven-publish")
        plugin("signing")
        plugin("io.spring.dependency-management")
        plugin("org.jetbrains.dokka")
        plugin("com.adarshr.test-logger")
        if (shouldApplyDetekt && !path.contains("examples")) {
            plugin("dev.detekt")
        }
        if (shouldApplyKover) {
            plugin("org.jetbrains.kotlinx.kover")
        }
    }

    pluginManager.withPlugin("dev.detekt") {
        extensions.configure<DetektExtension>("detekt") {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))
            baseline.set(rootProject.layout.projectDirectory.file("config/detekt/baseline-${project.name}.xml"))
        }
        configurations.matching { it.name == "detekt" }.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group == "org.jetbrains.kotlin") {
                    useVersion(getSupportedKotlinVersion())
                    because("Detekt must run with the Kotlin compiler version it was built against")
                }
            }
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        val kotlinCompatibilityVersion = 25
        val kotlinJvmTarget = JvmTarget.JVM_25
        kotlin {
            jvmToolchain(kotlinCompatibilityVersion)
            compilerOptions {
                languageVersion.set(KotlinVersion.KOTLIN_2_4)
                apiVersion.set(KotlinVersion.KOTLIN_2_4)
                jvmTarget.set(kotlinJvmTarget)
                freeCompilerArgs = listOf(
                    "-Xjsr305=strict",
                    "-jvm-default=enable",
                    "-Xstring-concat=indy",
                )
                val experimentalAnnotations = listOf(
                    "kotlin.RequiresOptIn",
                    "kotlin.ExperimentalStdlibApi",
                    "kotlin.contracts.ExperimentalContracts",
                    "kotlin.experimental.ExperimentalTypeInference",
                    "kotlinx.coroutines.ExperimentalCoroutinesApi",
                    "kotlinx.coroutines.InternalCoroutinesApi",
                    "kotlinx.coroutines.FlowPreview",
                    "kotlinx.coroutines.DelicateCoroutinesApi",
                )
                freeCompilerArgs.addAll(experimentalAnnotations.map { "-opt-in=$it" })
            }
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlinx.atomicfu") {
        atomicfu {
            transformJvm = true
            jvmVariant = "VH"
        }
    }

    tasks {
        abstract class SigningMutexService: BuildService<BuildServiceParameters.None>

        val signingMutex = gradle.sharedServices.registerIfAbsent("signing-mutex", SigningMutexService::class) {
            maxParallelUsages.set(1)
        }

        compileJava { options.isIncremental = true }
        compileKotlin { compilerOptions { incremental = true } }

        test {
            useJUnitPlatform()
            jvmArgs(
                "-Xshare:off",
                "-Xms2M",
                "-Xmx4G",
                "-XX:+UseG1GC",
                "-XX:+UnlockExperimentalVMOptions",
                "-XX:+EnableDynamicAgentLoading",
                "--enable-preview",
                "-Didea.io.use.nio2=true"
            )
            testLogging {
                showExceptions = true
                showCauses = true
                showStackTraces = true
                events("failed")
            }
        }

        withType<Sign>().configureEach {
            usesService(signingMutex)
        }

        testlogger {
            theme = com.adarshr.gradle.testlogger.theme.ThemeType.MOCHA_PARALLEL
            showFullStackTraces = true
        }

        withType<Detekt>().configureEach detekt@{
            reports.checkstyle.required.set(true)
            detektReportMerge.configure {
                dependsOn(this@detekt)
                input.from(this@detekt.reports.checkstyle.outputLocation)
            }
            verifyDetektCoverage.configure {
                moduleReports.from(this@detekt.reports.checkstyle.outputLocation)
            }
        }

        jar {
            manifest.attributes["Specification-Title"] = project.name
            manifest.attributes["Specification-Version"] = project.version
            manifest.attributes["Implementation-Title"] = project.name
            manifest.attributes["Implementation-Version"] = project.version
            manifest.attributes["Automatic-Module-Name"] = project.name.replace('-', '.')
            manifest.attributes["Created-By"] =
                "${System.getProperty("java.version")} (${System.getProperty("java.specification.vendor")})"
        }

        dokka {
            dokkaPublications.html {
                outputDirectory.set(layout.buildDirectory.dir("javadoc"))
            }
            dokkaSourceSets.configureEach {
                val dokkaModuleDoc = project.layout.projectDirectory.file("DOKKA.md").asFile
                includes.from(project.files(if (dokkaModuleDoc.exists()) "DOKKA.md" else "README.md"))
            }
        }

        clean {
            doLast {
                delete("./.project")
                delete("./out")
                delete("./bin")
            }
        }
    }

    dependencyManagement {
        setApplyMavenExclusions(false)
        imports {
            mavenBom(bt4kLibrary("bluetape4k-bom").get().toString())
            mavenBom("org.jetbrains.kotlinx:kotlinx-coroutines-bom:${bt4kVersion("kotlinx-coroutines")}")
            mavenBom("org.jetbrains.kotlin:kotlin-bom:${bt4kVersion("kotlin")}")
            mavenBom(rootBt4k.junit.bom.get().toString())
            mavenBom("org.testcontainers:testcontainers-bom:${bt4kVersion("testcontainers")}")
            mavenBom(bt4kLibrary("aws2-bom").get().toString())
        }

        dependencies {

            // <central-catalog-local-aliases>

            dependency("aws.sdk.kotlin:aws-config:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:aws-endpoint:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:aws-http:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:bedrockruntime:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:cloudwatch:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:cloudwatchlogs:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:dynamodb:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:dynamodbstreams:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:eventbridge:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:http-client-engine-crt:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:lambda:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:kinesis:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:kms:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:s3:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:s3control:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:s3tables:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:s3vectors:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:scheduler:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:sfn:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:secretsmanager:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:ses:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:sesv2:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:sns:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:sqs:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:ssm:${bt4kVersion("aws-kotlin")}")

            dependency("aws.sdk.kotlin:sts:${bt4kVersion("aws-kotlin")}")

            dependency("io.ktor:ktor-client-cio:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-client-content-negotiation:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-client-core:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-client-mock:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-serialization-jackson:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-server-cio:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-server-content-negotiation:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-server-core:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-server-netty:${bt4kVersion("ktor")}")

            dependency("io.ktor:ktor-server-test-host:${bt4kVersion("ktor")}")

            dependency("org.awaitility:awaitility-kotlin:${bt4kVersion("awaitility")}")

            dependency("org.jetbrains.exposed:exposed-bom:${bt4kVersion("exposed")}")

            dependency("org.jetbrains.kotlin:kotlin-bom:${bt4kVersion("kotlin")}")

            dependency("org.jetbrains.kotlinx:kotlinx-coroutines-bom:${bt4kVersion("kotlinx-coroutines")}")

            dependency("org.slf4j:jcl-over-slf4j:${bt4kVersion("slf4j")}")

            dependency("org.slf4j:jul-to-slf4j:${bt4kVersion("slf4j")}")

            dependency("org.slf4j:log4j-over-slf4j:${bt4kVersion("slf4j")}")

            dependency("org.springframework.boot:spring-boot-dependencies:${bt4kVersion("spring-boot")}")

            dependency("org.testcontainers:testcontainers-bom:${bt4kVersion("testcontainers")}")

            dependency("org.testcontainers:testcontainers-junit-jupiter:${bt4kVersion("testcontainers")}")

            dependency("org.testcontainers:testcontainers-localstack:${bt4kVersion("testcontainers")}")

            dependency("org.testcontainers:testcontainers-postgresql:${bt4kVersion("testcontainers")}")

            dependency("software.amazon.awssdk:apache5-client:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:auth:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:aws-core:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:aws-crt-client:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:bedrockruntime:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:cloudwatch:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:cloudwatchlogs:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:dynamodb-enhanced:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:ec2:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:eventbridge:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:imds:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:kinesis:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:lambda:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:kms:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:netty-nio-client:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:rds:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:s3:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:s3-transfer-manager:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:s3control:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:s3vectors:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:s3tables:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:scheduler:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:sdk-core:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:sfn:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:secretsmanager:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:ses:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:sesv2:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:sns:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:sqs:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:ssm:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:sts:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:test-utils:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:url-connection-client:${bt4kVersion("aws2")}")

            dependency("software.amazon.awssdk:utils:${bt4kVersion("aws2")}")

            // </central-catalog-local-aliases>
            dependency("org.postgresql:postgresql:${bt4kVersion("postgresql")}")
            dependency("org.slf4j:slf4j-api:${bt4kVersion("slf4j")}")
        }
    }

    dependencies {
        add("api", rootBt4k.jetbrains.annotations)

        add("implementation", rootLibs.kotlin.stdlib)
        add("implementation", rootLibs.kotlin.reflect)
        add("testImplementation", rootLibs.kotlin.test)
        add("testImplementation", rootLibs.kotlin.test.junit5)

        add("implementation", rootLibs.kotlinx.coroutines.core)
        add("implementation", rootBt4k.kotlinx.atomicfu)

        add("api", bt4kLibrary("slf4j-api"))
        add("testImplementation", rootBt4k.logback.asProvider())
        add("testImplementation", rootLibs.jcl.over.slf4j)
        add("testImplementation", rootLibs.jul.to.slf4j)
        add("testImplementation", rootLibs.log4j.over.slf4j)

        add("testImplementation", rootLibs.junit.jupiter)
        add("testRuntimeOnly", rootLibs.junit.platform.engine)

        add("testImplementation", rootLibs.awaitility.kotlin)
        add("testImplementation", rootBt4k.mockk)
    }

    publishing {
        publications {
            if (!project.path.contains("examples")) {
                create<MavenPublication>("BluetapeAws") {
                    val sourcesJar = tasks.register<Jar>("sourcesJar") {
                        archiveClassifier.set("sources")
                        from(sourceSets["main"].allSource)
                    }
                    val javadocJar = tasks.register<Jar>("javadocJar") {
                        archiveClassifier.set("javadoc")
                        from(layout.buildDirectory.dir("javadoc"))
                    }
                    from(components["java"])
                    artifact(sourcesJar)
                    artifact(javadocJar)

                    pom {
                        name.set(project.name)
                        description.set("Kotlin/JVM AWS SDK v2 and AWS Kotlin SDK wrappers with Spring Boot integration — part of the bluetape4k ecosystem")
                        url.set("https://github.com/bluetape4k/bluetape4k-aws")
                        licenses {
                            license {
                                name.set("The Apache License, Version 2.0")
                                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            }
                        }
                        developers {
                            developer {
                                id.set("debop")
                                name.set("Sunghyouk Bae")
                                email.set("sunghyouk.bae@gmail.com")
                            }
                        }
                        scm {
                            connection.set("scm:git:git://github.com/bluetape4k/bluetape4k-aws.git")
                            developerConnection.set("scm:git:ssh://github.com/bluetape4k/bluetape4k-aws.git")
                            url.set("https://github.com/bluetape4k/bluetape4k-aws")
                        }
                    }
                }
            }
        }
        repositories {
            if (project.path == ":bluetape4k-aws-ktor") {
                maven {
                    name = "issue659AwsKtorConsumer"
                    url = uri(rootProject.layout.buildDirectory.dir("repositories/issue659-aws-ktor"))
                }
            }
        }
    }

    tasks.withType<GenerateMavenPom>().configureEach {
        notCompatibleWithConfigurationCache(
            "Spring dependency-management 1.1.7 configures Maven POM generation through a detached configuration that Gradle 9.7 cannot restore from the configuration cache.",
        )
    }

    configurePublishingSigning("BluetapeAws")
}

val awsKtorProject = project(":bluetape4k-aws-ktor")
val awsKtorConsumerRepository = layout.buildDirectory.dir("repositories/issue659-aws-ktor")
val awsKtorPublicationMetadata = awsKtorProject.layout.buildDirectory.file("publications/BluetapeAws/module.json")
val prepareIssue659AwsKtorConsumerRepository = tasks.register("prepareIssue659AwsKtorConsumerRepository") {
    group = "verification"
    description = "Creates isolated first-party stubs for the published aws-ktor Gradle metadata consumer fixture."
    dependsOn(awsKtorProject.tasks.named("generateMetadataFileForBluetapeAwsPublication"))
    inputs.file(awsKtorPublicationMetadata)
    outputs.dir(awsKtorConsumerRepository)
    doLast {
        val repository = awsKtorConsumerRepository.get().asFile
        val metadata = groovy.json.JsonSlurper().parse(awsKtorPublicationMetadata.get().asFile) as Map<*, *>
        val apiVariant = (metadata["variants"] as List<*>).asSequence()
            .map { it as Map<*, *> }
            .first { it["name"] == "apiElements" }
        val apiDependencies = (apiVariant["dependencies"] as? List<*>).orEmpty()
            .asSequence()
            .map { it as Map<*, *> }
            .toList()
        val leakedJavaDependencies = apiDependencies.filter { dependency ->
            val group = dependency["group"] as? String
            val module = dependency["module"] as? String
            group == "software.amazon.awssdk" ||
                (group.orEmpty().startsWith("io.github.bluetape4k") && module == "bluetape4k-aws-java")
        }
        if (leakedJavaDependencies.isNotEmpty()) {
            throw GradleException(
                "Published aws-ktor API metadata must not expose AWS Java SDK dependencies: $leakedJavaDependencies",
            )
        }
        val internalDependencies = apiDependencies.asSequence()
            .filter { (it["group"] as? String).orEmpty().startsWith("io.github.bluetape4k") }
            .mapNotNull { dependency ->
                val group = dependency["group"] as? String ?: return@mapNotNull null
                val module = dependency["module"] as? String ?: return@mapNotNull null
                val version = (dependency["version"] as? Map<*, *>)?.get("requires") as? String
                    ?: return@mapNotNull null
                Triple(group, module, version)
            }
            .toList()

        repository.deleteRecursively()
        internalDependencies.forEach { (group, module, version) ->
            val artifactDirectory = repository.resolve(group.replace('.', '/')).resolve(module).resolve(version)
            artifactDirectory.mkdirs()
            artifactDirectory.resolve("$module-$version.pom").writeText(
                """<?xml version="1.0" encoding="UTF-8"?>
                    |<project xmlns="http://maven.apache.org/POM/4.0.0">
                    |  <modelVersion>4.0.0</modelVersion>
                    |  <groupId>$group</groupId>
                    |  <artifactId>$module</artifactId>
                    |  <version>$version</version>
                    |</project>
                    |""".trimMargin(),
            )
            JarOutputStream(artifactDirectory.resolve("$module-$version.jar").outputStream()).use { }
        }
    }
}

val publishIssue659AwsKtorConsumerModule =
    awsKtorProject.tasks.named("publishBluetapeAwsPublicationToIssue659AwsKtorConsumerRepository")
publishIssue659AwsKtorConsumerModule.configure {
    dependsOn(prepareIssue659AwsKtorConsumerRepository)
}
tasks.register<GradleBuild>("verifyAwsKtorPublishedConsumer") {
    group = "verification"
    description = "Resolves published aws-ktor Gradle metadata from an isolated external consumer build."
    dependsOn(prepareIssue659AwsKtorConsumerRepository, publishIssue659AwsKtorConsumerModule)
    dir = file("aws-ktor/src/consumerFixture/published-consumer")
    tasks = listOf("resolveAwsKtorPublishedApi")
    startParameter.projectProperties = mapOf(
        "awsKtorConsumerRepository" to awsKtorConsumerRepository.get().asFile.absolutePath,
        "awsKtorGroup" to awsKtorProject.group.toString(),
        "awsKtorVersion" to awsKtorProject.version.toString(),
        // Keep the standalone consumer fixture on a published BOM version.
        "awsKtorCentralBom" to "io.github.bluetape4k:bluetape4k-dependencies:2.0.0",
        "awsKotlinVersion" to bt4kVersion("aws-kotlin"),
    )
}

extensions.configure<NmcpAggregationExtension>("nmcpAggregation") {
    centralPortal {
        username.set(centralUser)
        password.set(centralPassword)
        publishingType.set("AUTOMATIC")
        uploadSnapshotsParallelism.set(centralSnapshotsParallelism)
    }
}

val manualModuleInventory = layout.buildDirectory.file("manual/module-inventory.json")

tasks.register("exportManualModuleInventory") {
    group = "documentation"
    description = "Exports the registered Gradle project inventory for manual validation."

    val repositoryRoot = project.rootDir.toPath()
    val modules = project.subprojects.sortedBy(Project::getPath).map { module ->
        val sourceDir = repositoryRoot.relativize(module.projectDir.toPath())
            .toString().replace(File.separatorChar, '/')
        val kind = if (sourceDir.startsWith("examples/")) "example" else "library"
        linkedMapOf(
            "gradlePath" to module.path,
            "projectName" to module.name,
            "sourceDir" to sourceDir,
            "kind" to kind,
        )
    }
    val inventoryJson = groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(modules)) + "\n"
    inputs.property("inventoryJson", inventoryJson)
    outputs.file(manualModuleInventory)
    doLast {
        outputs.files.singleFile.apply {
            parentFile.mkdirs()
            writeText(inventoryJson)
        }
    }
}

dependencies {
    subprojects
        .filterNot { it.path.contains("examples") }
        .forEach { add("nmcpAggregation", rootDependencies.project(mapOf("path" to it.path))) }
}

if (shouldApplyKover) {
    dependencies {
        subprojects
            .filter { it.name != "bluetape4k-aws-bom" && !it.path.contains("examples") }
            .forEach { sub -> add("kover", rootDependencies.project(mapOf("path" to sub.path))) }
    }
}
