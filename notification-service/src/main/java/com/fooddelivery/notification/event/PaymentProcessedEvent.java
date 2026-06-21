package com.fooddelivery.notification.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
public class PaymentProcessedEvent {
    private Long orderId;
    private String customerId;
    private String paymentId;
    private boolean success;
    private String failureReason;
    private LocalDateTime processedAt;
}
