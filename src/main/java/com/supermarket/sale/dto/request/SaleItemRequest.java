package com.supermarket.sale.dto.request;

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
public class SaleItemRequest {

    @NotNull(message = "{validation.sale.productId.required}")
    private Long productId;

    @NotNull(message = "{validation.sale.quantity.required}")
    @DecimalMin(value = "0.001", message = "{validation.sale.quantity.min}")
    @Digits(integer = 9, fraction = 3, message = "{validation.sale.quantity.digits}")
    private BigDecimal quantity;

    /** Set by the till when the weight was typed by hand instead of scanned; optional, defaults to false. */
    private boolean manualWeight;
}
