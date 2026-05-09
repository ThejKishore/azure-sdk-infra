plugins {
    java
    application
}

group = "com.tk.learn"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Azure Resource Manager – umbrella artifact (includes storage, network, compute, etc.)
    implementation("com.azure.resourcemanager:azure-resourcemanager:2.44.0")

    // Azure Identity – DefaultAzureCredential / ClientSecretCredential, etc.
    implementation("com.azure:azure-identity:1.15.4")

    // SLF4J simple back-end (suppresses "no SLF4J provider" warnings)
    implementation("org.slf4j:slf4j-simple:2.0.17")

    implementation("io.avaje:avaje-config:5.1")

    // JUnit 5 for testing
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.10.2")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.2")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks.test {
    useJUnitPlatform()
}

application {
    mainClass.set("com.tk.learn.datalake.Main")
}
