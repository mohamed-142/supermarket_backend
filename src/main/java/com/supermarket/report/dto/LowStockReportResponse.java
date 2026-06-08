package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class LowStockReportResponse {

    private final LocalDateTime generatedAt;
    private final int totalItems;
    private final List<LowStockItemResponse> items;
}
