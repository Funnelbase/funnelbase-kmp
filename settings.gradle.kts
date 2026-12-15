pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "funnelbase-kmp-root"

// The library. Its directory name is its artifact id: `com.funnel-base:funnelbase-kmp`.
include(":funnelbase-kmp")

// The demo: a trading app in Compose Multiplatform (demo/README.md). `:demo:shared` is every
// screen, `:demo:androidApp` the Android app around it; the iOS app is the Xcode project in
// demo/iosApp.
include(":demo:shared", ":demo:androidApp")
