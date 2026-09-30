package com.supermarket.stock.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.supermarket.common.util.TrimToNullDeserializer;
import com.supermarket.stock.entity.StockMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** A correction entered by hand: a count difference, damaged goods or expired goods, always with a reason. */
@Getter
@Setter
@NoArgsConstructor
public class AdjustStockRequest {

    @NotNull(message = "{validation.stock.productId.required}")
    private Long productId;

    /** One of the adjustment types; the others are recorded by the system. */
    @NotNull(message = "{validation.stock.type.required}")
    private StockMovementType type;

    @NotNull(message = "{validation.stock.quantity.required}")
    @DecimalMin(value = "0.001", message = "{validation.stock.quantity.min}")
    @Digits(integer = 9, fraction = 3, message = "{validation.stock.quantity.digits}")
    private BigDecimal quantity;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @NotBlank(message = "{validation.stock.reason.required}")
    @Size(max = 500, message = "{validation.stock.reason.size}")
    private String reason;
}
