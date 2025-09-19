package com.example.order.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import jakarta.persistence.EntityManagerFactory;

/**
 * Transaction management configuration for the Order Service.
 * Ensures proper transactional semantics across all service operations.
 */
@Configuration
@EnableTransactionManagement(
    proxyTargetClass = true,
    order = 100
)
public class TransactionConfig {

    /**
     * Configures the JPA transaction manager for the application.
     * This manager handles all database transactions including:
     * - Order creation and modifications
     * - Inventory updates
     * - Outbox event persistence
     */
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        JpaTransactionManager transactionManager = new JpaTransactionManager();
        transactionManager.setEntityManagerFactory(entityManagerFactory);

        // Enable nested transactions for outbox pattern
        transactionManager.setNestedTransactionAllowed(true);

        // Set default timeout for long-running operations
        transactionManager.setDefaultTimeout(30); // 30 seconds

        return transactionManager;
    }
}
