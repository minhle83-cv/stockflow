package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.PageResponse;
import com.example.stockflow.dto.StockReceiptRequest;
import com.example.stockflow.dto.StockReceiptResponse;
import com.example.stockflow.dto.StockReceiptResponse.Header;
import com.example.stockflow.entity.TransactionType;
import com.example.stockflow.service.StockOperationsService;
import com.example.stockflow.service.WarehouseQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/stock-{direction:in|out}")
@RequiredArgsConstructor
public class StockReceiptController {

    private final StockOperationsService operations;
    private final WarehouseQueryService queries;

    @PostMapping
    public ResponseEntity<ApiResponse<StockReceiptResponse>> create(@PathVariable String direction,
            @Valid @RequestBody StockReceiptRequest request, Principal principal) {
        StockReceiptResponse receipt = direction.equals("in")
                ? operations.receive(request,principal.getName()) : operations.dispatch(request,principal.getName());
        return ApiResponse.created("Stock receipt recorded",receipt);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StockReceiptResponse>> detail(@PathVariable String direction,
            @PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched stock receipt",operations.receipt(type(direction),id));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<Header>>> list(@PathVariable String direction,
            @RequestParam(required = false) @Positive Long warehouseId, @RequestParam(required = false) @Positive Long supplierId,
            @RequestParam(required = false) @Size(max = 50) String search,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy, @RequestParam(defaultValue = "desc") String sortDir) {
        return ApiResponse.ok("Fetched stock receipts",PageResponse.from(queries.receipts(type(direction),warehouseId,
                supplierId,search,from,to,page,size,sortBy,sortDir)));
    }

    private TransactionType type(String direction) {
        return direction.equals("in") ? TransactionType.IMPORT : TransactionType.EXPORT;
    }
}
