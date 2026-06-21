package com.fooddelivery.notification.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OrderStatusChangedEvent {
    private Long orderId;
    private String customerId;
    private String customerEmail;
    private String restaurantName;
    private String previousStatus;
    private String newStatus;
    private LocalDateTime changedAt;
}
