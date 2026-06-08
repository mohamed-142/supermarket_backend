package com.supermarket.report.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.supermarket.cashier.entity.SessionStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SessionSummaryReportResponse {

    private final Long sessionId;
    private final Long employeeId;
    private final String username;
    private final String fullName;
    private final SessionStatus status;
    private final LocalDateTime openedAt;
    private final LocalDateTime closedAt;
    private final BigDecimal openingCash;
    private final BigDecimal closingCash;
    private final BigDecimal expectedClosingCash;
    private final int totalSales;
    private final BigDecimal totalRevenue;
    private final int cashSalesCount;
    private final BigDecimal cashRevenue;
}
