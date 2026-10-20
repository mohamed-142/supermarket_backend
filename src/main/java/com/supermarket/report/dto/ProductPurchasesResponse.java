package com.supermarket.report.dto;

import com.supermarket.product.entity.UnitOfMeasure;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ProductPurchasesResponse {

    private final Long productId;
    private final String sku;
    private final String nameAr;
    private final String nameEn;
    private final UnitOfMeasure unitOfMeasure;
    private final BigDecimal quantity;
    private final BigDecimal totalCost;
    /** totalCost / quantity, to the piastre. */
    private final BigDecimal averageUnitCost;
}
