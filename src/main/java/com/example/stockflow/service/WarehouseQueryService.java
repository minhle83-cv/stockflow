package com.example.stockflow.service;

import com.example.stockflow.dto.DashboardResponse;
import com.example.stockflow.dto.InventoryResponse;
import com.example.stockflow.dto.StockReceiptResponse.Header;
import com.example.stockflow.entity.TransactionType;
import com.example.stockflow.exception.BadRequestException;
import com.example.stockflow.exception.ResourceNotFoundException;
import com.example.stockflow.repository.ProductRepository;
import com.example.stockflow.repository.WarehouseReadRepository;
import com.example.stockflow.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WarehouseQueryService {

    private final WarehouseReadRepository reads;
    private final ProductRepository products;
    private final WarehouseRepository warehouses;

    public Page<Header> receipts(TransactionType type, Long warehouse, Long supplier, String search,
            LocalDate from, LocalDate to, int page, int size, String sortBy, String sortDir) {
        validateDates(from, to);
        return reads.receipts(type, warehouse, supplier, search, from, to, PageQuery.of(page,size,sortBy,sortDir,
                Set.of("id","code","createdAt","totalAmount")));
    }

    public Page<InventoryResponse> inventory(Long product, Long warehouse, Long category, String search,
            String status, int page, int size, String sortBy, String sortDir) {
        if (warehouse != null && !warehouses.existsById(warehouse)) {
            throw new ResourceNotFoundException("Warehouse not found: " + warehouse);
        }
        if (status != null && !Set.of("IN_STOCK","LOW_STOCK","OUT_OF_STOCK").contains(status)) {
            throw new BadRequestException("Unsupported stock status");
        }
        return reads.inventory(product,warehouse,category,search,status,PageQuery.of(page,size,sortBy,sortDir,
                Set.of("id","sku","name","quantity","warehouseId")));
    }

    public InventoryResponse.ProductStock productStock(Long id) {
        if (!products.existsById(id)) throw new ResourceNotFoundException("Product not found: " + id);
        List<InventoryResponse> balances = reads.productStock(id);
        return new InventoryResponse.ProductStock(id, balances.stream().mapToLong(InventoryResponse::quantity).sum(),balances);
    }

    public DashboardResponse dashboard(LocalDate from, LocalDate to, int limit) {
        LocalDate end = to == null ? LocalDate.now() : to;
        validateDates(from, end);
        LocalDate start = from == null ? end.minusDays(89) : from;
        validateDates(start, end);
        if (ChronoUnit.DAYS.between(start,end) > 365) throw new BadRequestException("Use a date range of up to 366 days");
        return reads.dashboard(start,end,limit);
    }

    private void validateDates(LocalDate from, LocalDate to) {
        if ((from != null && (from.getYear() < 1900 || from.getYear() > 9998))
                || (to != null && (to.getYear() < 1900 || to.getYear() > 9998))
                || (from != null && to != null && from.isAfter(to))) {
            throw new BadRequestException("Invalid date range");
        }
    }
}
