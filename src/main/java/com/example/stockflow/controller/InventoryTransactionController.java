package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.DashboardStatsResponse;
import com.example.stockflow.dto.PageResponse;
import com.example.stockflow.dto.TransactionRequest;
import com.example.stockflow.dto.TransactionResponse;
import com.example.stockflow.entity.TransactionType;
import java.security.Principal;
import com.example.stockflow.service.InventoryTransactionService;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class InventoryTransactionController {

    private final InventoryTransactionService transactionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_STAFF') or (hasRole('SALES_STAFF') and #request.type == T(com.example.stockflow.entity.TransactionType).EXPORT)")
    public ResponseEntity<ApiResponse<TransactionResponse>> createTransaction(@Valid @RequestBody TransactionRequest request, Principal principal) {
        return ApiResponse.created("Transaction created successfully", transactionService.createTransaction(request, principal.getName()));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByProduct(
            @PathVariable @Positive Long productId) {
        return ApiResponse.ok("Fetched transactions", transactionService.getTransactionsByProduct(productId));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> getAllTransactionsPaged(
            @RequestParam(required = false) @Positive Long productId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @Positive Long warehouseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        return ApiResponse.ok("Fetched transactions", PageResponse.from(
                transactionService.getTransactionsPaged(productId, warehouseId, type, page, size, sortBy, sortDir)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> getDashboardStats() {
        return ApiResponse.ok("Fetched dashboard statistics", transactionService.getDashboardStats());
    }
}
