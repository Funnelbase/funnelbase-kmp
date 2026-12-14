import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.maven.publish)
}

group = providers.gradleProperty("GROUP").get()
version = providers.gradleProperty("VERSION_NAME").get()

kotlin {
    explicitApi()

    android {
        namespace = "com.funnelbase.kmp"
        compileSdk = libs.versions.androidCompileSdk.get().toInt()
        // The Android SDK's own floor: API 26 for java.time without desugaring.
        minSdk = libs.versions.androidMinSdk.get().toInt()
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        withHostTestBuilder {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// GROUP and VERSION_NAME come from the root gradle.properties; the artifact id is this module's
// name, `funnelbase-kmp`, with a suffix per target that Gradle resolves for the app.
mavenPublishing {
    pom {
        name.set("Funnelbase Kotlin Multiplatform SDK")
        description.set("Product analytics and push for Kotlin Multiplatform apps on Android and iOS, over the Funnelbase Android and iOS SDKs.")
    }
}
