package com.fooddelivery.order.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Consumed from Kafka topic "payment.processed".
 * Drives the Saga to either CONFIRMED or PAYMENT_FAILED state.
 *
 * Saga step 2 (Choreography):
 *   PaymentService ──publish──► payment.processed ──► OrderService
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PaymentProcessedEvent {
    private Long orderId;
    private String customerId;
    private String paymentId;
    private boolean success;
    private String failureReason;
    private LocalDateTime processedAt;
}
