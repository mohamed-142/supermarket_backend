package com.supermarket.sale.dto.response;

import com.supermarket.product.entity.UnitOfMeasure;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class SaleItemResponse {

    private final Long id;
    private final Long productId;
    private final String productNameAr;
    private final String productNameEn;
    private final String productSku;
    private final BigDecimal quantity;
    private final UnitOfMeasure unitOfMeasure;
    private final BigDecimal unitPrice;
    private final BigDecimal totalPrice;
    private final boolean manualWeight;
}
