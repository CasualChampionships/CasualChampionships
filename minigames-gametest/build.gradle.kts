plugins {
    id("casual.common-conventions")
}

fabricApi {
    @Suppress("UnstableApiUsage")
    configureTests {
        createSourceSet.set(true)
        modId.set("casual-tests")

        enableGameTests.set(true)
        enableClientGameTests.set(false)
        eula.set(true)
    }
}

arcade {
    testModules("gametest")
}

loom {
    runs {
        named("gameTest") {
            systemProperties.put(
                "fabric-api.gametest.report-file",
                layout.buildDirectory.file("gametest-report.xml").get().asFile.absolutePath
            )
        }
    }
}

dependencies {
    for (subproject in rootProject.subprojects) {
        if (subproject != project) {
            implementation(subproject)
        }
    }
}
