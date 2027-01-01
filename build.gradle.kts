plugins {
    java
    id("org.springframework.boot") version "4.2.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.openapi.generator") version "7.28.0"
}

group = "com.outlasttrialsstats"
version = file("version.txt").readText().trim()
description = "totstats-discord-bot"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-liquibase")
    implementation("net.dv8tion:JDA:6.8.0")
    implementation("org.springdoc:springdoc-openapi-starter-webflux-ui:3.3.1")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

    developmentOnly("org.springframework.boot:spring-boot-devtools")
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

openApiGenerate {
    inputSpec.set(layout.projectDirectory.file("src/main/resources/api/api.yml").asFile.path)
    generatorName = "spring"
    outputDir = layout.buildDirectory.dir("generated/openapi")
    apiPackage = "com.outlasttrialsstats.backend.api"
    modelPackage = "com.outlasttrialsstats.backend.api.model"
    configOptions = mapOf(
        "interfaceOnly" to "true",
        "reactive" to "true",
        "useSpringBoot3" to "true",
        "useTags" to "true",
        "useBeanValidation" to "true",
        "openApiNullable" to "false",
        "containerDefaultToNull" to "true",
        "hideGenerationTimestamp" to "true",
    )
}

tasks.openApiGenerate {
    // api.yml references sibling spec files, so track the whole directory for up-to-date checks
    inputs.dir("src/main/resources/api")
}

sourceSets.main {
    java.srcDir(tasks.openApiGenerate.map { "${it.outputDir.get()}/src/main/java" })
}

tasks.jar {
    enabled = false
}

tasks.test {
    useJUnitPlatform()
}
