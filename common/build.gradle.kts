plugins {
    id("java-library")
}

dependencies {
    // Core dependencies
    implementation("com.fasterxml.jackson.core:jackson-databind")
    implementation("org.springframework:spring-context")
    implementation("org.slf4j:slf4j-api")

    // Spring Boot dependencies for observability components
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    // Micrometer for metrics
    implementation("io.micrometer:micrometer-core")
    implementation("io.micrometer:micrometer-registry-prometheus")

    // Kafka dependencies
    implementation("org.springframework.kafka:spring-kafka:3.2.4")

    // Servlet API for the correlation ID filter
    compileOnly("jakarta.servlet:jakarta.servlet-api")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
}
