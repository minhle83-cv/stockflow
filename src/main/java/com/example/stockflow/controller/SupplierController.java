package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.PageResponse;
import com.example.stockflow.dto.SupplierDTO;
import com.example.stockflow.service.SupplierService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService suppliers;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<SupplierDTO>>> list(
            @RequestParam(required = false) @Size(max = 150) String search, @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy, @RequestParam(defaultValue = "asc") String sortDir) {
        return ApiResponse.ok("Fetched suppliers", PageResponse.from(suppliers.list(search, active, page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierDTO>> detail(@PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched supplier", suppliers.detail(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SupplierDTO>> create(@Valid @RequestBody SupplierDTO dto) {
        return ApiResponse.created("Supplier created", suppliers.save(null, dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierDTO>> update(@PathVariable @Positive Long id, @Valid @RequestBody SupplierDTO dto) {
        return ApiResponse.ok("Supplier updated", suppliers.save(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable @Positive Long id) {
        suppliers.delete(id);
        return ApiResponse.ok("Supplier deleted", null);
    }
}
