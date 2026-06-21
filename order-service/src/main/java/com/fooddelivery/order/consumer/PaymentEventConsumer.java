package com.fooddelivery.order.consumer;

import com.fooddelivery.order.event.PaymentProcessedEvent;
import com.fooddelivery.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Saga step 2 — listens to payment.processed events from payment-service.
 * On success: order moves to CONFIRMED.
 * On failure: order moves to PAYMENT_FAILED (compensating transaction).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final OrderService orderService;

    @KafkaListener(
            topics = "payment.processed",
            groupId = "order-service-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePaymentProcessed(PaymentProcessedEvent event, Acknowledgment ack) {
        log.info("Received PaymentProcessedEvent for order {} — success: {}",
                event.getOrderId(), event.isSuccess());
        try {
            orderService.handlePaymentResult(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process PaymentProcessedEvent for order {}: {}",
                    event.getOrderId(), e.getMessage());
            // In production: send to dead-letter queue (DLQ)
        }
    }
}
