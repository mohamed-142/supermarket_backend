package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class SupplierPurchasesResponse {

    private final Long supplierId;
    private final String supplierNameAr;
    private final String supplierNameEn;
    /** "New external supplier": deliveries waiting to be moved to their real supplier. */
    private final Boolean supplierIsPlaceholder;
    private final long deliveryCount;
    private final BigDecimal totalCost;
}
