package com.example.stockflow.service;

import com.example.stockflow.dto.DashboardStatsResponse;
import com.example.stockflow.dto.StockReceiptRequest;
import com.example.stockflow.dto.StockReceiptResponse;
import com.example.stockflow.dto.TransactionRequest;
import com.example.stockflow.dto.TransactionResponse;
import com.example.stockflow.entity.TransactionType;
import com.example.stockflow.exception.BadRequestException;
import com.example.stockflow.repository.WarehouseReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InventoryTransactionService {

    private final StockOperationsService operations;
    private final WarehouseReadRepository reads;
    private final WarehouseQueryService query;

    public TransactionResponse createTransaction(TransactionRequest request, String actor) {
        if (request.getWarehouseId() == null) throw new BadRequestException("Warehouse is required");
        StockReceiptRequest receipt = new StockReceiptRequest(request.getWarehouseId(),request.getSupplierId(),null,
                request.getNote(),List.of(new StockReceiptRequest.Line(request.getProductId(),request.getQuantity(),request.getUnitPrice())));
        StockReceiptResponse result = request.getType() == TransactionType.IMPORT
                ? operations.receive(receipt,actor) : operations.dispatch(receipt,actor);
        var header = result.receipt();
        var line = result.lines().getFirst();
        // The legacy endpoint returns the new receipt reference; history returns movement line IDs.
        return TransactionResponse.builder().id(header.id()).receiptId(header.id()).code(header.code())
                .warehouseId(header.warehouseId()).type(header.type()).note(header.note()).createdAt(header.createdAt())
                .productId(line.productId()).productName(line.productName()).quantity(line.quantity()).build();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByProduct(Long productId) {
        return getTransactionsPaged(productId,null,null,0,100,"createdAt","desc").getContent();
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionsPaged(Long productId, Long warehouseId, TransactionType type,
            int page, int size, String sortBy, String sortDir) {
        return reads.movements(productId,warehouseId,type,PageQuery.of(page,size,sortBy,sortDir,
                Set.of("id","createdAt","type","quantity")));
    }

    public DashboardStatsResponse getDashboardStats() {
        var kpis = query.dashboard(null,null,1).kpis();
        return DashboardStatsResponse.builder().totalProducts(kpis.totalProducts()).totalCategories(kpis.totalCategories())
                .totalImportTransactions(kpis.totalStockIn()).totalExportTransactions(kpis.totalStockOut()).build();
    }
}
