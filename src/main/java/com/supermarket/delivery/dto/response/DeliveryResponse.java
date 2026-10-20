package com.supermarket.delivery.dto.response;

import com.supermarket.delivery.entity.DeliveryStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** A delivery with its lines and photo ids; photos are fetched from {@code /api/deliveries/{id}/photos/{photoId}}. */
@Getter
@Builder
public class DeliveryResponse {

    private final Long id;
    private final String deliveryNumber;
    private final Long supplierId;
    private final String supplierNameAr;
    private final String supplierNameEn;
    private final Boolean supplierIsPlaceholder;
    private final String supplierNote;
    private final String invoiceNumber;
    private final BigDecimal totalCost;
    private final DeliveryStatus status;
    private final String cancelReason;
    private final LocalDateTime cancelledAt;
    private final String cancelledByUsername;
    private final String createdByUsername;
    private final LocalDateTime createdAt;
    private final List<DeliveryLineResponse> lines;
    private final List<Long> photoIds;
}
