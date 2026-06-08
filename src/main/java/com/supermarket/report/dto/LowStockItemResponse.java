package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LowStockItemResponse {

    private final Long productId;
    private final String sku;
    private final String name;
    private final int currentStock;
    private final int minimumStockLevel;
    private final int deficit;
}
