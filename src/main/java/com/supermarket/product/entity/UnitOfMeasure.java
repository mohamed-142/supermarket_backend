package com.supermarket.product.entity;

import java.math.BigDecimal;

public enum UnitOfMeasure {
    PIECE,
    KILOGRAM(true),
    GRAM(true),
    LITER(true),
    MILLILITER(true),
    BOTTLE,
    CAN,
    BOX,
    BAG,
    PACK,
    JAR,
    CARTON,
    TIN,
    TUBE,
    TUB,
    BLOCK,
    BUNCH,
    ROLL,
    DOZEN,
    DECK,
    CARD;

    private final boolean fractional;

    UnitOfMeasure() {
        this(false);
    }

    UnitOfMeasure(boolean fractional) {
        this.fractional = fractional;
    }

    /** Weight and volume units can be sold in fractions (e.g. 0.750 kg); all others only in whole units. */
    public boolean isFractional() {
        return fractional;
    }

    /** True if {@code quantity} is a valid amount of this unit: any value if fractional, else a whole number. */
    public boolean accepts(BigDecimal quantity) {
        return fractional || quantity.stripTrailingZeros().scale() <= 0;
    }
}
