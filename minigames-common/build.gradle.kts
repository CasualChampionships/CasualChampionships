plugins {
    id("casual.common-conventions")
}

arcade {
    devModules("datagen")
}

dependencies {
    implementation(libs.voicechat.api)
}
