package com.supermarket.sale.dto.response;

import com.supermarket.sale.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class SaleResponse {

    private final Long id;
    private final String receiptNumber;
    private final Long employeeId;
    private final String employeeUsername;
    private final Long sessionId;
    private final BigDecimal subtotal;
    private final BigDecimal discount;
    private final BigDecimal tax;
    private final BigDecimal total;
    private final PaymentMethod paymentMethod;
    private final List<SaleItemResponse> items;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
