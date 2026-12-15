import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Every screen of the demo, in shared code: one Compose Multiplatform module that the Android app
// (:demo:androidApp) and the iOS app (demo/iosApp) both show. It uses the SDK exactly as a
// customer's shared module would.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

/**
 * Which SDK the demo builds against: the source in this repository, or the released library from
 * Maven Central (`funnelbaseKmp` in gradle/libs.versions.toml). Set `FUNNELBASE_LOCAL_SDK` in
 * local.properties or the environment (demo/README.md, "Released or local").
 */
val localSdk: Boolean = run {
    val file = rootProject.layout.projectDirectory.file("local.properties")
    val fromFile = providers.fileContents(file).asText.orNull
        ?.lineSequence()
        ?.map(String::trim)
        ?.firstOrNull { it.startsWith("FUNNELBASE_LOCAL_SDK=") }
        ?.substringAfter('=')
    (fromFile ?: providers.environmentVariable("FUNNELBASE_LOCAL_SDK").orNull ?: "false").toBoolean()
}
logger.lifecycle(
    if (localSdk) ":demo:shared: building against the SDK's source here (FUNNELBASE_LOCAL_SDK)."
    else ":demo:shared: building against the released SDK ${libs.versions.funnelbaseKmp.get()}.",
)

kotlin {
    android {
        namespace = "com.funnelbase.demo.trading.shared"
        compileSdk {
            version = release(libs.versions.demoCompileSdk.get().toInt()) {
                minorApiLevel = libs.versions.demoCompileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.androidMinSdk.get().toInt()
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        withHostTestBuilder {}
    }

    // The framework the iOS app links. Static, so the Swift package the SDK brings is linked into
    // the app once (demo/README.md, "The iOS app").
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            if (localSdk) implementation(project(":funnelbase-kmp")) else implementation(libs.funnelbase.kmp)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.material.icons.extended)
            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
