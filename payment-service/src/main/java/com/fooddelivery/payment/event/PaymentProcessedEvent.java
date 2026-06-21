package com.fooddelivery.payment.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PaymentProcessedEvent {
    private Long orderId;
    private String customerId;
    private String paymentId;
    private boolean success;
    private String failureReason;
    private LocalDateTime processedAt;
}
