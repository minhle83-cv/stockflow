package com.example.stockflow.dto;

import com.example.stockflow.entity.InventoryTransaction.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    private Long id;
    private Long productId;
    private String productName;
    private TransactionType type;
    private Integer quantity;
    private String note;
    private LocalDateTime createdAt;
}