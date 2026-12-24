package com.example.stockflow.service;

import com.example.stockflow.dto.ProductRequest;
import com.example.stockflow.dto.ProductResponse;
import com.example.stockflow.entity.Product;
import com.example.stockflow.exception.BadRequestException;
import com.example.stockflow.exception.ResourceNotFoundException;
import com.example.stockflow.repository.CategoryRepository;
import com.example.stockflow.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private static final Set<String> SORT_FIELDS = Set.of("id", "sku", "name", "price", "quantity", "active");
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = Product.builder().build();
        apply(product, request);
        return mapToResponse(productRepository.save(product));
    }

    public Page<ProductResponse> getProductsPaged(String search, Long categoryId, Boolean active,
            int page, int size, String sortBy, String sortDir) {
        String sortField = "sellingPrice".equals(sortBy) ? "price" : sortBy;
        return productRepository.searchProducts(search, categoryId, active,
                PageQuery.of(page, size, sortField, sortDir, SORT_FIELDS)).map(this::mapToResponse);
    }

    public ProductResponse getProductById(Long id) {
        return mapToResponse(find(id));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = find(id);
        apply(product, request);
        return mapToResponse(product);
    }

    @Transactional
    public void deleteProduct(Long id) {
        productRepository.delete(find(id));
    }

    private Product find(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private void apply(Product product, ProductRequest request) {
        BigDecimal sellingPrice = request.getSellingPrice() == null ? request.getPrice() : request.getSellingPrice();
        if (sellingPrice == null) {
            throw new BadRequestException("Selling price is required");
        }
        if (request.getQuantity() != null && (product.getId() != null || request.getQuantity() != 0)) {
            throw new BadRequestException("Change stock through a stock receipt");
        }
        product.setSku(request.getSku().trim());
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setPrice(sellingPrice);
        product.setCategory(categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.getCategoryId())));
        if (request.getCostPrice() != null) product.setCostPrice(request.getCostPrice());
        if (request.getUnit() != null && !request.getUnit().isBlank()) product.setUnit(request.getUnit().trim());
        if (request.getMinStockLevel() != null) product.setMinStockLevel(request.getMinStockLevel());
        if (request.getActive() != null) product.setActive(request.getActive());
    }

    private ProductResponse mapToResponse(Product p) {
        return ProductResponse.builder()
                .id(p.getId()).sku(p.getSku()).name(p.getName()).description(p.getDescription())
                .price(p.getPrice()).sellingPrice(p.getPrice()).costPrice(p.getCostPrice()).unit(p.getUnit())
                .quantity(p.getQuantity() == null ? 0L : p.getQuantity()).minStockLevel(p.getMinStockLevel())
                .active(p.isActive()).categoryId(p.getCategory().getId()).categoryName(p.getCategory().getName())
                .build();
    }
}
