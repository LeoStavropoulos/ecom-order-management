package com.example.analytics.repository;

import com.example.analytics.domain.OrderStatusSummary;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderStatusSummaryRepository extends MongoRepository<OrderStatusSummary, String> {

    Optional<OrderStatusSummary> findByStatus(String status);
}
