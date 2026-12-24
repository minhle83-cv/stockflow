package com.example.stockflow.controller;

import com.example.stockflow.dto.ApiResponse;
import com.example.stockflow.dto.CategoryDTO;
import com.example.stockflow.service.CategoryService;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryDTO>>> getAll(@RequestParam(required = false) @Size(max = 100) String search) {
        return ApiResponse.ok("Fetched categories", categoryService.getAllCategories(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryDTO>> getById(@PathVariable @Positive Long id) {
        return ApiResponse.ok("Fetched category details", categoryService.getCategoryById(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryDTO>> create(@Valid @RequestBody CategoryDTO dto) {
        return ApiResponse.created("Category created successfully", categoryService.createCategory(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryDTO>> update(@PathVariable @Positive Long id, @Valid @RequestBody CategoryDTO dto) {
        return ApiResponse.ok("Category updated successfully", categoryService.updateCategory(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable @Positive Long id) {
        categoryService.deleteCategory(id);
        return ApiResponse.ok("Category deleted successfully", null);
    }
}
