import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    id("org.springframework.boot") version "4.2.0"
}

group = "com.example"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Las versiones las fija el BOM de Spring Boot. Solo ArchUnit queda fuera de él.
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("com.tngtech.archunit:archunit-junit5:1.5.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()

    // Mockito llega con el starter de test de Spring Boot. Desde el JDK 21 hay que cargarlo como
    // agente al arrancar la JVM de los tests; si se engancha en caliente, la JVM avisa de que
    // dejará de permitirlo. -Xshare:off evita el aviso de CDS que provoca cualquier agente.
    val mockitoJar = classpath.filter { it.name.startsWith("mockito-core-") }
    jvmArgumentProviders.add(
        CommandLineArgumentProvider {
            if (mockitoJar.isEmpty) emptyList() else listOf("-javaagent:${mockitoJar.asPath}", "-Xshare:off")
        },
    )
}
