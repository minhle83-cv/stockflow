package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.DashboardStatsResponse;
import com.example.stockflow.dto.TransactionRequest;
import com.example.stockflow.dto.TransactionResponse;
import com.example.stockflow.entity.InventoryTransaction.TransactionType;
import com.example.stockflow.service.InventoryTransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class InventoryTransactionController {

    private final InventoryTransactionService transactionService;

    @PostMapping
    public ResponseEntity<ApiResponse<TransactionResponse>> createTransaction(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionService.createTransaction(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Transaction created successfully"));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByProduct(@PathVariable Long productId) {
        List<TransactionResponse> response = transactionService.getTransactionsByProduct(productId);
        return ResponseEntity.ok(ApiResponse.success(response, "Fetched transactions successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<TransactionResponse>>> getAllTransactionsPaged(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        Page<TransactionResponse> response = transactionService.getTransactionsPaged(productId, type, page, size, sortBy, sortDir);
        return ResponseEntity.ok(ApiResponse.success(response, "Fetched transactions paged successfully"));
    }
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> getDashboardStats() {
        DashboardStatsResponse stats = transactionService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "Fetched dashboard statistics successfully"));
    }
}