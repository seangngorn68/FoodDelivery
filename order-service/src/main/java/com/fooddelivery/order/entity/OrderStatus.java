package com.fooddelivery.order.entity;

/**
 * Saga state machine:
 *
 *  PENDING
 *    └─► PAYMENT_PROCESSING  (after order created event published)
 *          ├─► CONFIRMED       (payment success event received)
 *          └─► PAYMENT_FAILED  (payment failure event received)
 *                └─► CANCELLED (compensating transaction)
 *  CONFIRMED
 *    └─► PREPARING
 *          └─► OUT_FOR_DELIVERY
 *                └─► DELIVERED
 */
public enum OrderStatus {
    PENDING,
    PAYMENT_PROCESSING,
    PAYMENT_FAILED,
    CONFIRMED,
    PREPARING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED
}
