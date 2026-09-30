package com.supermarket.cashier.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class OpenSessionRequest {

    @NotNull(message = "{validation.session.openingCash.required}")
    @DecimalMin(value = "0.00", message = "{validation.session.openingCash.min}")
    @Digits(integer = 8, fraction = 2, message = "{validation.session.openingCash.digits}")
    private BigDecimal openingCash;
}
