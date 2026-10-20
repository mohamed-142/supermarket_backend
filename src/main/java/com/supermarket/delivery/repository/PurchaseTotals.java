package com.supermarket.delivery.repository;

import com.supermarket.product.entity.UnitOfMeasure;

import java.math.BigDecimal;

/** Read-only sums over received (not cancelled) deliveries, for the purchases report. */
public final class PurchaseTotals {

    private PurchaseTotals() {
    }

    /** What was spent with one supplier. */
    public interface BySupplier {
        Long getSupplierId();
        String getNameAr();
        String getNameEn();
        Boolean getIsPlaceholder();
        Long getDeliveryCount();
        BigDecimal getTotalCost();
    }

    /** What was bought of one product, from one supplier. */
    public interface ByProduct {
        Long getProductId();
        String getSku();
        String getNameAr();
        String getNameEn();
        UnitOfMeasure getUnitOfMeasure();
        BigDecimal getQuantity();
        BigDecimal getTotalCost();
    }
}
