package com.example.stockflow.service;

import com.example.stockflow.dto.CategoryDTO;
import com.example.stockflow.entity.Category;
import com.example.stockflow.repository.CategoryRepository;
import com.example.stockflow.repository.ProductRepository;
import org.springframework.transaction.annotation.Transactional;
import com.example.stockflow.exception.ConflictException;
import com.example.stockflow.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository products;

    public List<CategoryDTO> getAllCategories(String search) {
        return categoryRepository.findByNameContainingIgnoreCaseOrderByNameAsc(search == null ? "" : search.trim()).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public CategoryDTO getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        return mapToDTO(category);
    }

    @Transactional
    public CategoryDTO createCategory(CategoryDTO dto) {
        if (categoryRepository.existsByName(dto.getName().trim())) {
            throw new ConflictException("Category name already exists!");
        }
        Category category = Category.builder()
                .name(dto.getName().trim())
                .description(dto.getDescription())
                .build();
        return mapToDTO(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDTO updateCategory(Long id, CategoryDTO dto) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        category.setName(dto.getName().trim());
        category.setDescription(dto.getDescription());
        return mapToDTO(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        if (products.existsByCategoryId(id)) {
            throw new ConflictException("Category is assigned to products");
        }
        categoryRepository.delete(category);
    }

    private CategoryDTO mapToDTO(Category category) {
        return CategoryDTO.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .build();
    }
}