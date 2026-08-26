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
    // Traduz o evento do Function URL em requisição de servlet, para o mesmo
    // código servir no Tomcat local e na função.
    implementation("com.amazonaws.serverless:aws-serverless-java-container-springboot3:2.1.5")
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

/**
 * Zip que a Lambda espera. O bootJar do Spring não serve: ele empacota as
 * dependências dentro de BOOT-INF, num formato que só o carregador de classes
 * do próprio Spring Boot entende.
 */
val pacoteDoLambda by tasks.registering(Zip::class) {
    archiveFileName.set("api.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    from(tasks.named("jar"))
    from(configurations.runtimeClasspath) { into("lib") }
}

tasks.named("build") { dependsOn(pacoteDoLambda) }

/**
 * O doclint fica ligado em tudo menos no grupo `missing`.
 *
 * O que ele passa a cobrar são erros de verdade: `@param` com nome que não
 * existe mais depois de um refactor, `{@link}` apontando para classe apagada,
 * HTML quebrado. Esses envelhecem em silêncio e o build agora não deixa.
 *
 * O grupo `missing` fica de fora por escolha: ele exigiria frase de resumo em
 * todo getter e uma linha de `@param` para cada um dos treze campos de um DTO
 * de exibição. Isso produz cerimônia, não clareza — e cerimônia obrigatória
 * ensina o time a escrever javadoc vazio só para o build passar.
 */
tasks.withType<Javadoc>().configureEach {
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        addStringOption("Xdoclint:all,-missing", "-quiet")
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()

    // O Docker 29 recusa versões de API abaixo da 1.40 e o cliente que o
    // Testcontainers embute ainda negocia a 1.32 — o daemon responde 400 e o
    // erro que aparece é "Could not find a valid Docker environment", que
    // manda procurar no lugar errado. A 1.43 é o maior denominador comum: o
    // Docker do runner do GitHub é mais antigo que o de uma máquina atual.
    systemProperty(
        "api.version",
        providers.environmentVariable("DOCKER_API_VERSION").getOrElse("1.43"))
    testLogging {
        events("passed", "skipped", "failed")
    }
}
