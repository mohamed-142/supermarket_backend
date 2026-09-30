package com.supermarket.product.scale;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Layout of the EAN-13 labels printed by in-store scales, e.g. {@code 20 12345 00750 C}:
 * prefix, item code (= product SKU), value (weight in grams or price in piastres), check digit.
 */
@ConfigurationProperties(prefix = "supermarket.scale-barcode")
public record ScaleBarcodeProperties(
        @DefaultValue("20") String prefix,
        @DefaultValue("5") int itemCodeLength,
        @DefaultValue("WEIGHT") ScaleValueType valueType,
        @DefaultValue("5") int valueLength) {

    /** True if {@code sku} can be printed as the item code of a scale label. */
    public boolean isValidItemCode(String sku) {
        return sku != null && sku.length() == itemCodeLength && sku.chars().allMatch(Character::isDigit);
    }
}
