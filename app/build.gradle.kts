import com.android.build.api.artifact.SingleArtifact
import javax.inject.Inject
import org.gradle.process.CommandLineArgumentProvider
import org.gradle.process.ExecOperations

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val MAX_PART = 999L
val MINOR_STEP = 1_000L
val MAJOR_STEP = 1_000_000L
val MAX_VERSION_CODE = 2_100_000_000L

val appVersion: String = providers.fileContents(rootProject.layout.projectDirectory.file("VERSION")).asText.get().trim()

fun versionCodeOf(version: String): Int {
    val parts = Regex("""(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)""").matchEntire(version)?.groupValues?.drop(1)?.map(String::toLong)
    require(parts != null) { "VERSION must be MAJOR.MINOR.PATCH with no suffix, and it is \"$version\"." }
    val (major, minor, patch) = parts
    require(minor <= MAX_PART && patch <= MAX_PART) { "VERSION $version: minor and patch must be at most $MAX_PART." }
    val code = major * MAJOR_STEP + minor * MINOR_STEP + patch
    require(code in 1..MAX_VERSION_CODE) { "VERSION $version gives versionCode $code, outside 1..$MAX_VERSION_CODE." }
    return code.toInt()
}

android {
    namespace = "net.shesh.android"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "net.shesh.android"
        minSdk = 30
        targetSdk = 37
        versionCode = versionCodeOf(appVersion)
        versionName = appVersion
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    androidResources {
        localeFilters += listOf("en", "iw")
        generateLocaleConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        checkDependencies = false
        disable += "GradleDependency"
        error += listOf("HardcodedText", "SetTextI18n", "MissingTranslation", "ExtraTranslation")
    }
}

kotlin {
    jvmToolchain(21)
}

abstract class CargoTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val rustSources: ConfigurableFileCollection

    @get:Input
    abstract val cargoArgs: ListProperty<String>

    @get:Internal
    abstract val rustDir: DirectoryProperty

    @get:Inject
    abstract val execOperations: ExecOperations

    @get:Inject
    abstract val fileOperations: FileSystemOperations

    protected fun cargo(vararg args: String) {
        execOperations.exec {
            workingDir = rustDir.get().asFile
            commandLine(listOf("cargo") + args)
        }
    }
}

abstract class CargoNdkTask : CargoTask() {
    @get:Input
    abstract val minSdk: Property<Int>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun build() {
        val out = outputDir.get().asFile
        val built = temporaryDir
        fileOperations.delete { delete(out, built) }
        cargo(
            "ndk", "-t", "arm64-v8a", "-t", "x86_64", "-P", minSdk.get().toString(), "-o", built.absolutePath,
            "build", "--locked", "--lib", "-p", "shesh-android", *cargoArgs.get().toTypedArray(),
        )
        fileOperations.copy {
            from(built) { include("*/$LIBRARY") }
            into(out)
        }
    }

    private companion object {
        const val LIBRARY = "libshesh_android.so"
    }
}

abstract class UniffiBindingsTask : CargoTask() {
    @get:Input
    abstract val profileDir: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:OutputDirectory
    abstract val hostLibDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val out = outputDir.get().asFile
        val hostLibs = hostLibDir.get().asFile
        fileOperations.delete { delete(out, hostLibs) }
        cargo("build", "--locked", "--lib", "-p", "shesh-android", *cargoArgs.get().toTypedArray())
        val library = rustDir.get().file("target/${profileDir.get()}/libshesh_android.so").asFile
        cargo(
            "run", "--locked", "--features", "cli", "--bin", "uniffi-bindgen", "-p", "shesh-android", "--",
            "generate", library.absolutePath, "--language", "kotlin", "--no-format", "--out-dir", out.absolutePath,
        )
        fileOperations.copy {
            from(library)
            into(hostLibs)
        }
    }
}

abstract class BundleNoticesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val notices: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fileOperations: FileSystemOperations

    @TaskAction
    fun copy() {
        fileOperations.sync {
            from(notices)
            into(outputDir)
        }
    }
}

abstract class HostLibraryArgument : CommandLineArgumentProvider {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val hostLibDir: ConfigurableFileCollection

    override fun asArguments(): Iterable<String> =
        listOf("-Djna.library.path=${hostLibDir.singleFile.absolutePath}")
}

abstract class ApkDirectoriesArgument : CommandLineArgumentProvider {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val apkDirs: ConfigurableFileCollection

    override fun asArguments(): Iterable<String> =
        listOf("-Dshesh.apkDirs=${apkDirs.files.joinToString(File.pathSeparator) { it.absolutePath }}")
}

val rustWorkspace: Directory = rootProject.layout.projectDirectory.dir("rust")
val rustInputs: FileTree = rustWorkspace.asFileTree.matching {
    include("Cargo.toml", "Cargo.lock", "rust-toolchain.toml", "shesh-android/**")
}

val bundleNotices = tasks.register<BundleNoticesTask>("bundleNotices") {
    notices.set(rootProject.layout.projectDirectory.file("THIRD_PARTY_NOTICES.md"))
    outputDir.set(layout.buildDirectory.dir("generated/notices"))
}

val apkDirectories = objects.newInstance<ApkDirectoriesArgument>()
val hostLibraries = mutableMapOf<String, HostLibraryArgument>()

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val debuggable = variant.debuggable
        val args = if (debuggable) listOf("--profile", "dev-android", "--features", "panic-probe") else listOf("--release")
        val profile = if (debuggable) "dev-android" else "release"

        val cargoNdk = tasks.register<CargoNdkTask>("cargoNdk$name") {
            rustSources.from(rustInputs)
            rustDir.set(rustWorkspace)
            cargoArgs.set(args)
            minSdk.set(variant.minSdk.apiLevel)
            outputDir.set(layout.buildDirectory.dir("generated/rustJniLibs/${variant.name}"))
        }
        val bindings = tasks.register<UniffiBindingsTask>("uniffiBindings$name") {
            rustSources.from(rustInputs)
            rustDir.set(rustWorkspace)
            cargoArgs.set(args)
            profileDir.set(profile)
            outputDir.set(layout.buildDirectory.dir("generated/uniffi/${variant.name}"))
            hostLibDir.set(layout.buildDirectory.dir("generated/rustHostLib/${variant.name}"))
        }
        variant.sources.jniLibs?.addGeneratedSourceDirectory(cargoNdk, CargoNdkTask::outputDir)
        variant.sources.kotlin?.addGeneratedSourceDirectory(bindings, UniffiBindingsTask::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(bundleNotices, BundleNoticesTask::outputDir)

        hostLibraries[variant.name] = objects.newInstance<HostLibraryArgument>().apply {
            hostLibDir.from(bindings.flatMap { it.hostLibDir })
        }
        apkDirectories.apkDirs.from(variant.artifacts.get(SingleArtifact.APK))
    }
}

tasks.withType<Test>().configureEach {
    val variantName = name.removePrefix("test").removeSuffix("UnitTest").replaceFirstChar { it.lowercase() }
    hostLibraries[variantName]?.let { jvmArgumentProviders.add(it) }
    jvmArgumentProviders.add(apkDirectories)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.biometric)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(variantOf(libs.jna) { artifactType("aar") })
    implementation(libs.okhttp)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.jna)
    testImplementation(libs.okhttp.mockwebserver)
}
