package com.example.stockflow.repository;

import com.example.stockflow.entity.StockIn;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockInRepository extends JpaRepository<StockIn, Long> {
    boolean existsBySupplierId(Long supplierId);
}
