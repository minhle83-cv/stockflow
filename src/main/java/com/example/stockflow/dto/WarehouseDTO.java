package com.example.stockflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WarehouseDTO {

    private Long id;

    @NotBlank(message = "Warehouse code is required")
    @Size(max = 255)
    private String code;

    @NotBlank(message = "Warehouse name is required")
    @Size(max = 255)
    private String name;

    @Size(max = 255)
    private String location;
    @Size(max = 255)
    private String description;
}