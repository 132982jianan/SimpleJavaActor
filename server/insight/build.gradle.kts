plugins {
    id("java-conventions")
}

dependencies {
    api(project(":common"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
