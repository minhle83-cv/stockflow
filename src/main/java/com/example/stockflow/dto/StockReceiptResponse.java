package com.example.stockflow.dto;

import com.example.stockflow.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record StockReceiptResponse(Header receipt, List<Line> lines) {

    public record Header(Long id, String code, TransactionType type,
                         Long warehouseId, String warehouseName, Long supplierId, String supplierName,
                         String recipientName, String createdBy, String note, BigDecimal totalAmount,
                         String status, LocalDateTime createdAt) {}

    public record Line(Long productId, String sku, String productName, int quantity,
                       BigDecimal unitPrice, BigDecimal subtotal) {}
}
