package com.supermarket.delivery.dto.response;

import com.supermarket.delivery.entity.DeliveryStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A delivery in a list, without its lines. */
@Getter
@Builder
public class DeliverySummaryResponse {

    private final Long id;
    private final String deliveryNumber;
    private final Long supplierId;
    private final String supplierNameAr;
    private final String supplierNameEn;
    private final Boolean supplierIsPlaceholder;
    private final String supplierNote;
    private final String invoiceNumber;
    private final BigDecimal totalCost;
    private final Integer lineCount;
    private final Integer photoCount;
    private final DeliveryStatus status;
    private final String createdByUsername;
    private final LocalDateTime createdAt;
}
