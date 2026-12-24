package com.example.stockflow.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequest {

    @NotBlank(message = "SKU cannot be blank")
    @Size(max = 50)
    private String sku;

    @NotBlank(message = "Product name cannot be blank")
    @Size(max = 100)
    private String name;

    @Size(max = 16000)
    private String description;

    @Positive(message = "Price must be greater than zero")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal price;

    @PositiveOrZero
    @Max(value = 0, message = "Create a stock receipt to change inventory")
    private Integer quantity;

    @Size(max = 30)
    private String unit;

    @PositiveOrZero
    @Digits(integer = 8, fraction = 2)
    private BigDecimal costPrice;

    @Positive
    @Digits(integer = 8, fraction = 2)
    private BigDecimal sellingPrice;

    @PositiveOrZero
    private Integer minStockLevel;

    private Boolean active;

    @NotNull(message = "Category ID is required")
    @Positive
    private Long categoryId;
}