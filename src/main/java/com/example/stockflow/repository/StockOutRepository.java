package com.example.stockflow.repository;

import com.example.stockflow.entity.StockOut;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockOutRepository extends JpaRepository<StockOut, Long> {
}
