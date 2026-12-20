plugins {
    id("java-conventions")
    application
}

dependencies {
    implementation(project(":common"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    configurations.configureEach {
        exclude(group = "commons-logging", module = "commons-logging")
        exclude(group = "ch.qos.logback", module = "logback-classic")
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logging")
    }
}

application {
    mainClass.set("game.robot.RobotMain")
    applicationDefaultJvmArgs = listOf(
        "-Dcom.google.protobuf.use_unsafe_pre22_gencode",
        "-Djdk.tracePinnedThreads=short",
    )
}
