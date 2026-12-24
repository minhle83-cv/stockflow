package com.example.stockflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private String sku;
    private String name;
    private String description;
    private BigDecimal price;
    private Long quantity;
    private String unit;
    private BigDecimal costPrice;
    private BigDecimal sellingPrice;
    private int minStockLevel;
    private boolean active;
    private Long categoryId;
    private String categoryName;
}