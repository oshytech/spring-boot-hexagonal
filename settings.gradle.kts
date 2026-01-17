plugins {
    // Descarga el JDK 21 que pide el toolchain si no hay uno instalado.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "orders-service-lite"
