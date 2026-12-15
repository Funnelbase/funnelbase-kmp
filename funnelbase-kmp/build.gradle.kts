import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.maven.publish)
}

// Set here, before the Kotlin plugin reads it: the Swift package's classes are imported under a
// Kotlin package made of the group and the module name (`swiftPMImport.com.funnel.base.funnelbase.kmp`).
group = providers.gradleProperty("GROUP").get()
version = providers.gradleProperty("VERSION_NAME").get()

// Where the iOS SDK's Swift package is read from. The published library always names the public
// repository; the property is for building against a copy of funnelbase-ios that is not released
// yet (docs/sdk-kmp.md, "Working on both SDKs").
val funnelbaseIosUrl = providers.gradleProperty("funnelbaseIosUrl")
    .orElse("https://github.com/Funnelbase/funnelbase-ios.git")

kotlin {
    explicitApi()
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }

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

    // The iOS SDK is a Swift package, and `FunnelbaseObjC` is its product for callers that cannot
    // use Swift. An app that depends on this library gets the package through it and declares
    // nothing itself. Kotlin's Swift package import is Alpha.
    swiftPMDependencies {
        // The iOS SDK's own floor.
        iosMinimumDeploymentTarget.set("16.0")
        swiftPackage(
            url = url(funnelbaseIosUrl.get()),
            version = exact(libs.versions.funnelbaseIos.get()),
            products = listOf(product("FunnelbaseObjC")),
        )
    }

    sourceSets {
        androidMain.dependencies {
            // `api`: an Android app still calls the Android SDK itself for the things that are
            // Android's alone, such as handing a Firebase message to `Analytics.push.handleMessage`.
            api(libs.funnelbase.android)
            implementation(libs.androidx.startup)
            implementation(libs.androidx.activity)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// GROUP and VERSION_NAME come from the root gradle.properties; the artifact id is this module's
// name, `funnelbase-kmp`, with a suffix per target that Gradle resolves for the app.
mavenPublishing {
    // Uploaded, never released by the build: a person publishes the deployment in the Central
    // Portal (RELEASING.md). Signed only when a key is given, so `publishToMavenLocal` needs none.
    publishToMavenCentral(automaticRelease = false)
    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }
    pom {
        name.set("Funnelbase Kotlin Multiplatform SDK")
        description.set("Product analytics and push for Kotlin Multiplatform apps on Android and iOS, over the Funnelbase Android and iOS SDKs.")
    }
}
