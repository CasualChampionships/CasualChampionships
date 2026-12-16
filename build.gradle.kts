plugins {
    id("casual.common-conventions")
    alias(libs.plugins.lens)
}

arcade {
    modules("arcade")
}

dependencies {
    include(libs.map.canvas)
    include(libs.polymer.core)

    include(implementation(libs.voicechat.api.get())!!)
    include(implementation(libs.casual.database.get())!!)
    include(implementation(libs.simple.config.get())!!)

    for (subproject in subprojects) {
        if (subproject.path != ":minigames-gametest") {
            include(implementation(subproject)!!)
        }
    }
}