package com.fooddelivery.notification.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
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
