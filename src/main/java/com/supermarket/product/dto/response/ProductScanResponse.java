package com.supermarket.product.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/** What a scanned code resolved to. */
@Getter
@Builder
public class ProductScanResponse {

    private final ProductResponse product;

    /** Quantity read from a scale label, in the product's unit; null for an ordinary barcode. */
    private final BigDecimal quantity;

    /** True if the code was a scale label rather than the product's own barcode. */
    private final boolean scaleLabel;
}
