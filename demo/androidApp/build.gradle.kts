// The Android app of the demo: one Activity that shows the shared screens (:demo:shared).
//
// No `org.jetbrains.kotlin.android` plugin: AGP 9 has built-in Kotlin support and rejects it.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// Firebase's own plugin reads google-services.json into the build. That file names a real Firebase
// project, is gitignored, and most people cloning this repo do not have one — so the plugin is
// applied only when it is there, and the app builds and runs either way, with push through a
// custom gateway instead. Checked through `providers` rather than `File.exists()` so the
// configuration cache treats the file as an input and notices when it appears.
val googleServicesJson = providers.fileContents(layout.projectDirectory.file("google-services.json")).asText
if (googleServicesJson.isPresent) {
    apply(plugin = "com.google.gms.google-services")
    logger.lifecycle(":demo:androidApp: google-services.json found — Firebase push is wired in.")
} else {
    logger.lifecycle(
        ":demo:androidApp: no google-services.json — the app builds without Firebase. " +
            "Register a token by hand on the Notifications screen (demo/README.md).",
    )
}

/**
 * Reads a key from the gitignored `local.properties` at the repository root.
 *
 * Via `providers.fileContents` rather than `File.inputStream()` so the configuration cache
 * tracks the file as an input. Read it directly and a stale cached value survives every edit —
 * which, for an ingest key, means silently building against the wrong credentials.
 */
val localProperties: Provider<Map<String, String>> =
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText
        .map { text ->
            text.lineSequence()
                .map(String::trim)
                .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains('=') }
                .associate { line ->
                    val index = line.indexOf('=')
                    line.take(index).trim() to line.substring(index + 1).trim()
                }
        }
        .orElse(emptyMap())

fun analyticsSetting(key: String, default: String): String =
    localProperties.get()[key] ?: providers.environmentVariable(key).orNull ?: default

android {
    namespace = "com.funnelbase.demo.trading"
    compileSdk {
        version = release(libs.versions.demoCompileSdk.get().toInt()) {
            minorApiLevel = libs.versions.demoCompileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        // The same application id as the Android, iOS and Flutter demos: one product, and one app
        // in the dashboard with an ingest key per platform.
        applicationId = "com.analytics.demo.trading"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.demoTargetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    buildTypes {
        debug {
            // 10.0.2.2 is the emulator's route to the host machine, where a local ingestion
            // server listens. On a physical device this needs the host's LAN address instead.
            // No key is committed: set ANALYTICS_API_KEY_DEBUG in local.properties (demo/README.md).
            analyticsBuildConfig(
                endpoint = analyticsSetting("ANALYTICS_ENDPOINT_DEBUG", "http://10.0.2.2:8080"),
                apiKey = analyticsSetting("ANALYTICS_API_KEY_DEBUG", ""),
            )
        }
        release {
            isMinifyEnabled = false
            analyticsBuildConfig(
                endpoint = analyticsSetting("ANALYTICS_ENDPOINT_RELEASE", "https://ingest.example.com"),
                apiKey = analyticsSetting("ANALYTICS_API_KEY_RELEASE", ""),
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

/** The two analytics settings, as BuildConfig fields the Application hands to shared code. */
fun com.android.build.api.dsl.ApplicationBuildType.analyticsBuildConfig(endpoint: String, apiKey: String) {
    buildConfigField("String", "ANALYTICS_ENDPOINT", "\"$endpoint\"")
    buildConfigField("String", "ANALYTICS_API_KEY", "\"$apiKey\"")
}

dependencies {
    implementation(project(":demo:shared"))
    implementation(libs.androidx.activity.compose)
    // Push through Firebase: one messaging service from the Android SDK's repository, and no push
    // code in this app. It hands each message to the Android SDK, the same instance the shared
    // code drives. The module resolves without a Firebase project; only the plugin above needs one.
    implementation(libs.funnelbase.android.fcm)
}
