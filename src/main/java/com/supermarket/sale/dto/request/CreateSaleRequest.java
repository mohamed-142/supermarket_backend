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

    @NotEmpty(message = "{validation.sale.items.required}")
    @Valid
    private List<SaleItemRequest> items;

    @NotNull(message = "{validation.sale.paymentMethod.required}")
    private PaymentMethod paymentMethod;

    @DecimalMin(value = "0.00", message = "{validation.sale.discount.min}")
    @Digits(integer = 8, fraction = 2, message = "{validation.sale.discount.digits}")
    private BigDecimal discount;
}
