package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.InventoryResponse;
import com.example.stockflow.dto.PageResponse;
import com.example.stockflow.service.WarehouseQueryService;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InventoryController {

    private final WarehouseQueryService queries;

    @GetMapping({"/inventory","/warehouses/{warehousePath}/inventory"})
    public ResponseEntity<ApiResponse<PageResponse<InventoryResponse>>> list(
            @PathVariable(required = false) @Positive Long warehousePath,
            @RequestParam(required = false) @Positive Long warehouseId, @RequestParam(required = false) @Positive Long categoryId,
            @RequestParam(required = false) @Positive Long productId, @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) String stockStatus, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size, @RequestParam(defaultValue = "sku") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return ApiResponse.ok("Fetched inventory",PageResponse.from(queries.inventory(productId,
                warehousePath == null ? warehouseId : warehousePath,categoryId,search,stockStatus,page,size,sortBy,sortDir)));
    }

    @GetMapping("/inventory/products/{id}")
    public ResponseEntity<ApiResponse<InventoryResponse.ProductStock>> product(@PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched product inventory",queries.productStock(id));
    }
}
