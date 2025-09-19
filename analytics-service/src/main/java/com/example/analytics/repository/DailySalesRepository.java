package com.example.analytics.repository;

import com.example.analytics.domain.DailySales;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailySalesRepository extends MongoRepository<DailySales, String> {

    Optional<DailySales> findByDate(LocalDate date);

    @Query("{'date': {$gte: ?0, $lte: ?1}}")
    List<DailySales> findByDateBetween(LocalDate fromDate, LocalDate toDate);
}
