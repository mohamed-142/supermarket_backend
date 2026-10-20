package com.supermarket.delivery.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.supermarket.common.util.TrimToNullDeserializer;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * Goods received from one supplier. The lines are checked by the delivery service rather than by annotations,
 * so each message can say which line (and which product) needs fixing.
 */
@Getter
@Setter
@NoArgsConstructor
public class CreateDeliveryRequest {

    public static final int MAX_LINES = 200;

    @NotNull(message = "{validation.delivery.supplierId.required}")
    private Long supplierId;

    /** Who really delivered; required when the supplier is "New external supplier". */
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 255, message = "{validation.delivery.supplierNote.size}")
    private String supplierNote;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 100, message = "{validation.delivery.invoiceNumber.size}")
    private String invoiceNumber;

    @NotEmpty(message = "{validation.delivery.lines.required}")
    @Size(max = MAX_LINES, message = "{validation.delivery.lines.size}")
    private List<Line> lines;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Line {
        private Long productId;
        private BigDecimal quantity;
        /** What one unit cost; becomes the product's cost price. */
        private BigDecimal unitCost;
    }
}
