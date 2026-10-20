package com.supermarket.delivery.dto.response;

import com.supermarket.product.entity.UnitOfMeasure;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class DeliveryLineResponse {

    /** The RECEIVE stock movement this line is. */
    private final Long movementId;
    private final Long productId;
    private final String productSku;
    private final String productNameAr;
    private final String productNameEn;
    private final UnitOfMeasure unitOfMeasure;
    private final BigDecimal quantity;
    private final BigDecimal unitCost;
    /** quantity x unit cost, rounded to the piastre. */
    private final BigDecimal lineTotal;
}
