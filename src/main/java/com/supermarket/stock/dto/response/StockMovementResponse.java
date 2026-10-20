package com.supermarket.stock.dto.response;

import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.stock.entity.StockMovementType;
import com.supermarket.stock.entity.StockReferenceType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class StockMovementResponse {

    private final Long id;
    private final Long productId;
    private final String productSku;
    private final String productNameAr;
    private final String productNameEn;
    private final UnitOfMeasure unitOfMeasure;
    private final StockMovementType type;
    private final BigDecimal quantity;
    private final BigDecimal stockAfter;
    private final BigDecimal unitCost;
    /** The delivery of a receipt (or of a cancelled delivery's reversal); null for other movements. */
    private final Long deliveryId;
    private final String deliveryNumber;
    private final String supplierNameAr;
    private final String supplierNameEn;
    private final String invoiceNumber;
    private final StockReferenceType referenceType;
    private final Long referenceId;
    private final String reason;
    /** Null for movements the system recorded on its own (opening balances). */
    private final String employeeUsername;
    private final LocalDateTime createdAt;
}
