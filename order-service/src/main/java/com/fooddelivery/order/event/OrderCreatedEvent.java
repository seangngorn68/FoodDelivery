package com.fooddelivery.order.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Published to Kafka topic "order.created" when a new order is placed.
 * Payment Service and Notification Service subscribe to this topic.
 *
 * Saga step 1 (Choreography):
 *   OrderService  ──publish──► order.created ──► PaymentService
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OrderCreatedEvent {
    private Long orderId;
    private String customerId;
    private Long restaurantId;
    private String restaurantName;
    private BigDecimal totalAmount;
    private String paymentMethod;
    private String deliveryAddress;
    private String customerEmail;
    private LocalDateTime createdAt;
}
