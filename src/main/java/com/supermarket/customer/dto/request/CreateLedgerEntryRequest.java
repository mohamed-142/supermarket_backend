package com.supermarket.customer.dto.request;

import com.supermarket.customer.entity.LedgerTransactionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class CreateLedgerEntryRequest {

    @NotNull(message = "Transaction type is required")
    private LedgerTransactionType transactionType;

    private Long sessionId;

    @Size(max = 30, message = "Reference type must not exceed 30 characters")
    private String referenceType;

    private Long referenceId;

    @NotNull(message = "Amount is required")
    private BigDecimal amount;

    @Size(max = 1000, message = "Notes must not exceed 1000 characters")
    private String notes;
}
