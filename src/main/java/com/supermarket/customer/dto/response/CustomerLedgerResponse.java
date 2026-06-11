package com.supermarket.customer.dto.response;

import com.supermarket.customer.entity.LedgerTransactionType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class CustomerLedgerResponse {

    private Long id;
    private Long customerId;
    private Long sessionId;
    private LedgerTransactionType transactionType;
    private String referenceType;
    private Long referenceId;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String notes;
    private Long createdByEmployeeId;
    private String createdByEmployeeName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
