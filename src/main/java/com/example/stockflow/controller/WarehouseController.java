package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.WarehouseDTO;
import com.example.stockflow.service.WarehouseService;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<WarehouseDTO>>> getAll() {
        return ApiResponse.ok("Fetched warehouses", warehouseService.getAllWarehouses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WarehouseDTO>> getById(@PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched warehouse details", warehouseService.getWarehouseById(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WarehouseDTO>> create(@Valid @RequestBody WarehouseDTO dto) {
        return ApiResponse.created("Warehouse created successfully", warehouseService.createWarehouse(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WarehouseDTO>> update(@PathVariable @Positive Long id, @Valid @RequestBody WarehouseDTO dto) {
        return ApiResponse.ok("Warehouse updated successfully", warehouseService.updateWarehouse(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable @Positive Long id) {
        warehouseService.deleteWarehouse(id);
        return ApiResponse.ok("Warehouse deleted successfully", null);
    }
}
