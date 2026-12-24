package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.PageResponse;
import com.example.stockflow.dto.ProductRequest;
import com.example.stockflow.dto.ProductResponse;
import com.example.stockflow.service.ProductService;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request) {
        return ApiResponse.created("Product created successfully", productService.createProduct(request));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getProducts(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) @Positive Long categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ApiResponse.ok("Fetched products", PageResponse.from(
                productService.getProductsPaged(search, categoryId, active, page, size, sortBy, sortDir)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched product details", productService.getProductById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(@PathVariable @Positive Long id,
            @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product updated successfully", productService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable @Positive Long id) {
        productService.deleteProduct(id);
        return ApiResponse.ok("Product deleted successfully", null);
    }
}
