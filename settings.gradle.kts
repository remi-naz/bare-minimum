rootProject.name = "BareMinimum"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":androidApp")
include(":shared")

include(":core:common")
include(":core:model")
include(":core:designsystem")
include(":core:database")
include(":core:datastore")
include(":core:domain")
include(":core:data")

include(":feature:timer:api")
include(":feature:timer:impl")
include(":feature:timesheet:api")
include(":feature:timesheet:impl")
include(":feature:calendar:api")
include(":feature:calendar:impl")
include(":feature:settings:api")
include(":feature:settings:impl")
include(":feature:entry:api")
include(":feature:entry:impl")

include(":tools:konsist")
