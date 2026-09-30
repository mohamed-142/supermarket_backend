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

    @NotNull(message = "{validation.ledger.transactionType.required}")
    private LedgerTransactionType transactionType;

    private Long sessionId;

    @Size(max = 30, message = "{validation.ledger.referenceType.size}")
    private String referenceType;

    private Long referenceId;

    @NotNull(message = "{validation.ledger.amount.required}")
    private BigDecimal amount;

    @Size(max = 1000, message = "{validation.ledger.notes.size}")
    private String notes;
}
