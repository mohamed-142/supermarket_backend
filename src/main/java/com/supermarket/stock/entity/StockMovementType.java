package com.supermarket.stock.entity;

/**
 * Why a product's stock changed. Only adjustments are entered by hand; the rest are recorded by the system
 * when the matching event happens (a delivery received or cancelled, a sale, a return, history starting).
 */
public enum StockMovementType {

    OPENING_BALANCE(true, false),
    RECEIVE(true, false),
    /** A cancelled delivery's line taken back out of stock. */
    DELIVERY_CANCELLED(false, false),
    SALE(false, false),
    RETURN(true, false),
    ADJUSTMENT_IN(true, true),
    ADJUSTMENT_OUT(false, true),
    DAMAGE(false, true),
    EXPIRED(false, true);

    private final boolean incoming;
    private final boolean adjustment;

    StockMovementType(boolean incoming, boolean adjustment) {
        this.incoming = incoming;
        this.adjustment = adjustment;
    }

    /** True if it adds to stock, false if it takes stock away. */
    public boolean isIncoming() {
        return incoming;
    }

    /** True for the types staff enter by hand, each with a reason. */
    public boolean isAdjustment() {
        return adjustment;
    }
}
