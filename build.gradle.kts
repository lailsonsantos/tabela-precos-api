plugins {
    java
    alias(libs.plugins.springBoot)
    alias(libs.plugins.dependencyManagement)
}

group = "br.com.tabelaprecos"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.flywaydb:flyway-core")
    // Só o presigner: o upload vai do navegador direto ao bucket, então a API
    // não precisa do cliente de transferência.
    implementation(platform("software.amazon.awssdk:bom:2.34.0"))
    implementation("software.amazon.awssdk:s3")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    // Versão gerenciada pelo BOM do Spring Boot: uma versão a menos para
    // manter alinhada na mão.
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()

    // O Docker 29 recusa versões de API abaixo da 1.40, e o cliente que o
    // Testcontainers embute ainda negocia a 1.32 — o daemon responde 400 e o
    // erro que aparece é "Could not find a valid Docker environment", que
    // manda procurar no lugar errado. Dá para sobrescrever pelo ambiente em
    // máquinas com Docker antigo.
    systemProperty(
        "api.version",
        providers.environmentVariable("DOCKER_API_VERSION").getOrElse("1.44"))
    testLogging {
        events("passed", "skipped", "failed")
    }
}
