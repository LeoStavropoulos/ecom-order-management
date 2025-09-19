package com.example.notification.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ListenerExecutionFailedException.class)
    public ResponseEntity<Map<String, Object>> handleKafkaListenerException(ListenerExecutionFailedException e) {
        String correlationId = MDC.get("correlationId");
        logger.error("Kafka listener execution failed [correlationId: {}]", correlationId, e);

        Map<String, Object> errorResponse = Map.of(
            "error", "Kafka processing error",
            "message", e.getMessage(),
            "timestamp", Instant.now(),
            "correlationId", correlationId != null ? correlationId : "unknown"
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception e) {
        String correlationId = MDC.get("correlationId");
        logger.error("Unexpected error occurred [correlationId: {}]", correlationId, e);

        Map<String, Object> errorResponse = Map.of(
            "error", "Internal server error",
            "message", "An unexpected error occurred",
            "timestamp", Instant.now(),
            "correlationId", correlationId != null ? correlationId : "unknown"
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
}
