package com.example.stockflow.repository;

import com.example.stockflow.entity.InventoryTransaction;
import com.example.stockflow.entity.InventoryTransaction.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByProductId(Long productId);

    @Query("SELECT t FROM InventoryTransaction t WHERE " +
            "(:productId IS NULL OR t.product.id = :productId) AND " +
            "(:type IS NULL OR t.type = :type)")
    Page<InventoryTransaction> searchTransactions(
            @Param("productId") Long productId,
            @Param("type") TransactionType type,
            Pageable pageable
    );

    long countByType(TransactionType type);
}