package com.example.eshop.dto.product;

import com.example.eshop.dto.category.CategoryResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponse {

    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private String imageUrl;
    private String modelUrl;
    private CategoryResponse category;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}
