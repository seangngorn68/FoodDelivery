package com.fooddelivery.payment.consumer;

import com.fooddelivery.payment.event.OrderCreatedEvent;
import com.fooddelivery.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Saga step 1 — listens to order.created events from order-service.
 * Triggers payment processing and publishes the result back.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final PaymentService paymentService;

    @KafkaListener(
            topics = "order.created",
            groupId = "payment-service-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderCreated(OrderCreatedEvent event, Acknowledgment ack) {
        log.info("Received OrderCreatedEvent for order {} — amount: {} method: {}",
                event.getOrderId(), event.getTotalAmount(), event.getPaymentMethod());
        try {
            paymentService.processPayment(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing payment for order {}: {}", event.getOrderId(), e.getMessage());
            // In production: retry with exponential backoff, then DLQ
        }
    }
}
