package com.example.stockflow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(Kpis kpis, LocalDate from, LocalDate to, List<Daily> daily,
                                List<WarehouseStock> byWarehouse, StockCounts stockStates,
                                List<ProductStock> lowStock, List<ProductStock> outOfStock,
                                List<StockReceiptResponse.Header> recentReceipts) {
    public record Kpis(long totalProducts, long totalCategories, long totalWarehouses, long totalSuppliers,
                       long totalQuantity, BigDecimal inventoryValue, long totalStockIn, long totalStockOut,
                       long totalReceivedQuantity, long totalDispatchedQuantity) {}
    public record Daily(LocalDate date, long receivedQuantity, long dispatchedQuantity, long stockIn, long stockOut) {}
    public record WarehouseStock(long warehouseId, String name, long quantity, BigDecimal value) {}
    public record StockCounts(long inStock, long lowStock, long outOfStock) {}
    public record ProductStock(long productId, String sku, String name, long quantity, int minStockLevel) {}
}
