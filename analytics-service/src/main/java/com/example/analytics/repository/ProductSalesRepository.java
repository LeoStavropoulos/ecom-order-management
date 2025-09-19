package com.example.analytics.repository;

import com.example.analytics.domain.ProductSales;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSalesRepository extends MongoRepository<ProductSales, String> {

    Optional<ProductSales> findByProductIdAndDate(String productId, LocalDate date);

    @Query("{'date': {$gte: ?0, $lte: ?1}}")
    List<ProductSales> findByDateBetween(LocalDate fromDate, LocalDate toDate);
}
