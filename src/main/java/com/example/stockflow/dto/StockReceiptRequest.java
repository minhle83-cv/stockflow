package com.example.stockflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record StockReceiptRequest(
        @NotNull @Positive Long warehouseId,
        @Positive Long supplierId,
        @Size(max = 150) String recipientName,
        @Size(max = 255) String note,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Line> lines
) {
    public record Line(
            @NotNull @Positive Long productId,
            @NotNull @Min(1) @Max(1_000_000) Integer quantity,
            @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal unitPrice
    ) {}
}
