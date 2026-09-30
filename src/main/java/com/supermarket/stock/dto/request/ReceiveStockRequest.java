package com.supermarket.stock.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.supermarket.common.util.TrimToNullDeserializer;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Goods delivered to the shop. Supplier details are free text until suppliers are managed (G2.5). */
@Getter
@Setter
@NoArgsConstructor
public class ReceiveStockRequest {

    @NotNull(message = "{validation.stock.productId.required}")
    private Long productId;

    @NotNull(message = "{validation.stock.quantity.required}")
    @DecimalMin(value = "0.001", message = "{validation.stock.quantity.min}")
    @Digits(integer = 9, fraction = 3, message = "{validation.stock.quantity.digits}")
    private BigDecimal quantity;

    /** When given, becomes the product's cost price (latest cost). */
    @DecimalMin(value = "0.01", message = "{validation.stock.unitCost.min}")
    @Digits(integer = 8, fraction = 2, message = "{validation.stock.unitCost.digits}")
    private BigDecimal unitCost;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 150, message = "{validation.stock.supplierName.size}")
    private String supplierName;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 100, message = "{validation.stock.supplierInvoiceNumber.size}")
    private String supplierInvoiceNumber;
}
