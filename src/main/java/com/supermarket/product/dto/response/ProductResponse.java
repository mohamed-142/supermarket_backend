package com.supermarket.product.dto.response;

import com.supermarket.product.entity.UnitOfMeasure;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class ProductResponse {

    private final Long id;
    private final String sku;
    private final String barcode;
    private final String name;
    private final String description;
    private final BigDecimal sellingPrice;
    private final BigDecimal costPrice;
    private final BigDecimal stockQuantity;
    private final BigDecimal minimumStockLevel;
    private final UnitOfMeasure unitOfMeasure;
    private final Long categoryId;
    private final String categoryName;
    private final Boolean isActive;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
