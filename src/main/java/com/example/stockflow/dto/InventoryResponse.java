package com.example.stockflow.dto;

import java.util.List;

public record InventoryResponse(long productId, String sku, String productName, long categoryId,
                                long warehouseId, String warehouseName, int quantity, int minStockLevel,
                                String stockStatus) {

    public record ProductStock(long productId, long totalQuantity, List<InventoryResponse> warehouses) {}
}
