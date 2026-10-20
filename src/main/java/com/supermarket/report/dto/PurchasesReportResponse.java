package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** What the shop spent on goods, per supplier (biggest first). Cancelled deliveries do not count. */
@Getter
@Builder
public class PurchasesReportResponse {

    private final LocalDate from;
    private final LocalDate to;
    private final long deliveryCount;
    private final BigDecimal totalCost;
    private final List<SupplierPurchasesResponse> suppliers;
}
