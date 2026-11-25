
package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.WarehouseDTO;
import com.example.stockflow.service.WarehouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    // GET: Get all warehouses
    @GetMapping
    public ResponseEntity<ApiResponse<List<WarehouseDTO>>> getAllWarehouses() {

        List<WarehouseDTO> warehouses = warehouseService.getAllWarehouses();

        return ResponseEntity.ok(
                ApiResponse.<List<WarehouseDTO>>builder()
                        .status(HttpStatus.OK.value())
                        .message("Fetched all warehouses")
                        .data(warehouses)
                        .build()
        );
    }

    // GET: Get warehouse by ID
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WarehouseDTO>> getWarehouseById(
            @PathVariable Long id) {

        WarehouseDTO warehouse = warehouseService.getWarehouseById(id);

        return ResponseEntity.ok(
                ApiResponse.<WarehouseDTO>builder()
                        .status(HttpStatus.OK.value())
                        .message("Fetched warehouse details")
                        .data(warehouse)
                        .build()
        );
    }

    // POST: Create warehouse
    @PostMapping
    public ResponseEntity<ApiResponse<WarehouseDTO>> createWarehouse(
            @Valid @RequestBody WarehouseDTO dto) {

        WarehouseDTO created = warehouseService.createWarehouse(dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.<WarehouseDTO>builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Warehouse created successfully")
                        .data(created)
                        .build()
        );
    }

    // PUT: Update warehouse
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WarehouseDTO>> updateWarehouse(
            @PathVariable Long id,
            @Valid @RequestBody WarehouseDTO dto) {

        WarehouseDTO updated = warehouseService.updateWarehouse(id, dto);

        return ResponseEntity.ok(
                ApiResponse.<WarehouseDTO>builder()
                        .status(HttpStatus.OK.value())
                        .message("Warehouse updated successfully")
                        .data(updated)
                        .build()
        );
    }

    // DELETE: Delete warehouse
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteWarehouse(
            @PathVariable Long id) {

        warehouseService.deleteWarehouse(id);

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .status(HttpStatus.OK.value())
                        .message("Warehouse deleted successfully")
                        .data(null)
                        .build()
        );
    }
}
