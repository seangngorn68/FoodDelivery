package com.fooddelivery.order.event;

import com.fooddelivery.order.entity.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Published to "order.status.changed" whenever an order moves to a new status.
 * Notification-service consumes this to alert the customer at each step.
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OrderStatusChangedEvent {
    private Long orderId;
    private String customerId;
    private String customerEmail;
    private String restaurantName;
    private OrderStatus previousStatus;
    private OrderStatus newStatus;
    private LocalDateTime changedAt;
}
