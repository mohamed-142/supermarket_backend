package com.supermarket.report.dto;

import com.supermarket.sale.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Builder
public class SalesReportResponse {

    private final LocalDate from;
    private final LocalDate to;
    private final int totalSales;
    private final BigDecimal totalRevenue;
    private final BigDecimal totalDiscount;
    private final BigDecimal totalTax;
    private final Map<PaymentMethod, Long> salesByPaymentMethod;
    private final Map<PaymentMethod, BigDecimal> revenueByPaymentMethod;
}
