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

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.001", message = "Quantity must be greater than 0")
    @Digits(integer = 9, fraction = 3, message = "Quantity must have at most 3 decimal places")
    private BigDecimal quantity;

    /** Set by the till when the weight was typed by hand instead of scanned; optional, defaults to false. */
    private boolean manualWeight;
}
