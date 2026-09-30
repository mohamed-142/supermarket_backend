package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class LowStockItemResponse {

    private final Long productId;
    private final String sku;
    private final String nameAr;
    private final String nameEn;
    private final BigDecimal currentStock;
    private final BigDecimal minimumStockLevel;
    private final BigDecimal deficit;
}
