plugins {
    id("java-conventions")
    alias(libs.plugins.protobuf)
}

val protocolDirs = listOf(file("../../protobuf/client"), file("../../protobuf/rpc"))
val protocolSources = protocolDirs.map { dir ->
    fileTree(dir) {
        include("**/*.proto")
    }
}

tasks.processResources {
    from(protocolSources)
}

dependencies {
    api(libs.reflections)
    api(libs.gson)
    api(libs.jackson.databind)
    api(libs.jackson.dataformat.yaml)
    api(libs.jackson.datatype.jsr310)

    // MongoDB 同步驱动 + BSON（5.5.1）
    api(libs.mongodb.driver.sync)
    api(libs.mongodb.driver.core)
    api(libs.bson)

    // Redis Lettuce（6.4.0.RELEASE）
    api(libs.lettuce.core)
    implementation(libs.commons.pool2)
    implementation(libs.caffeine)

    // 日志（SLF4J 2.0.16 + Log4j2 2.24.1）
    api(libs.slf4j.api)
    api(libs.log4j.core)
    runtimeOnly(libs.log4j.slf4j2.impl)
    runtimeOnly(libs.log4j.layout.template.json)

    // Nacos 3.1.0（pure 分类器）
    api(libs.nacos.client) {
        artifact {
            classifier = "pure"
        }
    }
    api(libs.nacos.common)
    api(libs.nacos.api)

    // Netty 4.1.112.Final
    api(libs.netty.all)

    // Protobuf 4.33.0 与 grpc-java 1.68.1
    api(libs.protobuf.java)
    api(libs.protobuf.java.util)
    api(libs.grpc.stub)
    api(libs.grpc.protobuf)
    api(libs.grpc.services)
    compileOnly(libs.javax.annotation.api)
    runtimeOnly(libs.grpc.netty.shaded)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    configurations.configureEach {
        exclude(group = "commons-logging", module = "commons-logging")
        exclude(group = "ch.qos.logback", module = "logback-classic")
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logging")
    }
}

val protocolDescriptorSet = layout.buildDirectory.file("descriptors/protocols.pb")
tasks.test {
    inputs.file(protocolDescriptorSet)
    systemProperty("game.protocolDescriptorSet", protocolDescriptorSet.get().asFile.absolutePath)
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}"
    }
    plugins {
        create("grpc") {
            artifact = "io.grpc:protoc-gen-grpc-java:${libs.versions.grpc.get()}"
        }
    }
    generateProtoTasks {
        ofSourceSet("main").forEach { task ->
            task.addSourceDirs(files(protocolSources))
            task.generateDescriptorSet = true
            task.descriptorSetOptions.path = protocolDescriptorSet.get().asFile.absolutePath
        }
        all().forEach { task ->
            task.addIncludeDir(files(protocolDirs))
            task.plugins {
                create("grpc")
            }
        }
    }
}
