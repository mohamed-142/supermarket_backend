package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ProductSalesReportResponse {

    private final Long productId;
    private final String sku;
    private final String nameAr;
    private final String nameEn;
    private final BigDecimal totalQuantitySold;
    private final BigDecimal totalRevenue;
}
