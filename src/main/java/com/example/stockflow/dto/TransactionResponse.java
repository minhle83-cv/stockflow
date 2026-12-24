package com.example.stockflow.dto;

import com.example.stockflow.entity.TransactionType;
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
    private Long warehouseId;
    private Long receiptId;
    private String code;
    private TransactionType type;
    private Integer quantity;
    private String note;
    private LocalDateTime createdAt;
}