package com.supermarket.report.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class CashierSalesReportResponse {

    private final Long employeeId;
    private final String username;
    private final String fullName;
    private final LocalDate from;
    private final LocalDate to;
    private final int totalSales;
    private final BigDecimal totalRevenue;
    private final BigDecimal totalDiscount;
}
