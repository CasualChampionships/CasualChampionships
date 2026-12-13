pluginManagement {
    includeBuild("build-logic")

    repositories {
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
        }
        maven("https://maven.casualchampionships.net/snapshots") {
            name = "CasualChampionships"
            content { includeGroupAndSubgroups("net.casualchampionships") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("libs.versions.toml"))
        }
    }
}

rootProject.name = "CasualChampionships"

include(
    ":minigames-common",
    ":minigames-duels",
    ":minigames-gametest",
    ":minigames-lobby",
    ":minigames-missile-wars",
    ":minigames-uhc",
)
