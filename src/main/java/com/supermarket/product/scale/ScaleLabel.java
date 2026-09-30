package com.supermarket.product.scale;

import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.product.entity.UnitOfMeasure;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A decoded scale label.
 *
 * @param itemCode  the product SKU printed on the label
 * @param valueType what {@code value} means
 * @param value     grams for {@link ScaleValueType#WEIGHT}, piastres for {@link ScaleValueType#PRICE}
 */
public record ScaleLabel(String itemCode, ScaleValueType valueType, int value) {

    private static final int GRAMS_PER_KILOGRAM_EXPONENT = 3;
    private static final int PIASTRES_PER_UNIT_EXPONENT = 2;
    private static final int QUANTITY_SCALE = 3;

    /**
     * The quantity this label stands for, in the unit the product is sold by. A price label is converted
     * at the product's current {@code unitPrice}; the price printed on the label is never charged as is.
     */
    public BigDecimal quantityIn(UnitOfMeasure unit, BigDecimal unitPrice) {
        return switch (valueType) {
            case WEIGHT -> weightIn(unit);
            case PRICE -> priceToQuantity(unit, unitPrice);
        };
    }

    private BigDecimal weightIn(UnitOfMeasure unit) {
        BigDecimal grams = BigDecimal.valueOf(value);
        return switch (unit) {
            case KILOGRAM -> grams.movePointLeft(GRAMS_PER_KILOGRAM_EXPONENT);
            case GRAM -> grams;
            default -> throw new BusinessValidationException(
                    "Scale label for SKU " + itemCode + " is a weight label, but the product is not sold by weight ("
                    + unit + ")");
        };
    }

    private BigDecimal priceToQuantity(UnitOfMeasure unit, BigDecimal unitPrice) {
        if (!unit.isFractional()) {
            throw new BusinessValidationException(
                    "Scale label for SKU " + itemCode + " is a price label, but the product is not sold by weight or"
                    + " volume (" + unit + ")");
        }
        BigDecimal price = BigDecimal.valueOf(value).movePointLeft(PIASTRES_PER_UNIT_EXPONENT);
        return price.divide(unitPrice, QUANTITY_SCALE, RoundingMode.HALF_UP);
    }
}
