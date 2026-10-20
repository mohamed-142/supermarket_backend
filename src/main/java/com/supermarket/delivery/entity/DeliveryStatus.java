package com.supermarket.delivery.entity;

public enum DeliveryStatus {
    /** Its lines are in stock. */
    RECEIVED,
    /** Taken back out of stock by an admin, with a reason; kept for the record, left out of purchase totals. */
    CANCELLED
}
