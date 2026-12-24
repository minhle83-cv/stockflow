package com.example.stockflow.dto;

import com.example.stockflow.entity.TransactionType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TransactionRequest {

    @NotNull(message = "Product ID is required")
    @Positive
    private Long productId;

    @NotNull(message = "Transaction type is required")
    private TransactionType type;

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be greater than zero")
    @Max(1_000_000)
    private Integer quantity;

    @Size(max = 255)
    private String note;

    @Positive
    private Long warehouseId;

    @Positive
    private Long supplierId;

    @PositiveOrZero
    @Digits(integer = 8, fraction = 2)
    private BigDecimal unitPrice;
}