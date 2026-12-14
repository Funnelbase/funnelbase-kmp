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
