package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** What the shop bought from one supplier, per product (biggest spend first). */
@Getter
@Builder
public class SupplierPurchasesReportResponse {

    private final Long supplierId;
    private final String supplierNameAr;
    private final String supplierNameEn;
    private final LocalDate from;
    private final LocalDate to;
    private final long deliveryCount;
    private final BigDecimal totalCost;
    private final List<ProductPurchasesResponse> products;
}
