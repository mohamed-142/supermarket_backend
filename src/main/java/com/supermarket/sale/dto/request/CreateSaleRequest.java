package com.supermarket.sale.dto.request;

import com.supermarket.sale.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CreateSaleRequest {

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<SaleItemRequest> items;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    @DecimalMin(value = "0.00", message = "Discount cannot be negative")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal discount;
}
