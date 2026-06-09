package com.supermarket.cashier.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.supermarket.cashier.entity.SessionStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CashierSessionResponse {

    private final Long id;
    private final Long employeeId;
    private final String employeeUsername;
    private final String employeeFullName;
    private final OffsetDateTime openedAt;
    private final OffsetDateTime closedAt;
    private final BigDecimal openingCash;
    private final BigDecimal closingCash;
    private final BigDecimal expectedClosingCash;
    private final SessionStatus status;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
}
