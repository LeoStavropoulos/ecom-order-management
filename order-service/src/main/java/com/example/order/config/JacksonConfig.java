package com.example.order.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Jackson configuration to prevent serialization issues and ensure proper JSON handling.
 */
@Configuration
public class JacksonConfig {

    /**
     * Configure ObjectMapper to handle serialization edge cases and prevent errors.
     */
    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // Prevent serialization failures on empty beans (like Spring proxies)
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

        // Handle Java 8+ time types properly
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // Ignore unknown properties during deserialization
        mapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        // Handle null values gracefully
        mapper.configure(SerializationFeature.WRITE_NULL_MAP_VALUES, false);

        return mapper;
    }
}
