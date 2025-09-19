package com.example.order.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Repository configuration class for Order Service.
 * Enables JPA repositories with custom implementation scanning and transaction management.
 */
@Configuration
@EnableJpaRepositories(
    basePackages = "com.example.order.repository",
    repositoryImplementationPostfix = "Impl"
)
@EnableTransactionManagement
public class RepositoryConfig {
    // Configuration class for repository setup
    // Spring Boot will auto-configure most JPA settings, but this ensures
    // proper scanning of custom repository implementations
}
