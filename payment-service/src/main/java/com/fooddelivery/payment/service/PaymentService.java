package com.fooddelivery.payment.service;

import com.fooddelivery.payment.entity.Payment;
import com.fooddelivery.payment.entity.PaymentStatus;
import com.fooddelivery.payment.event.OrderCreatedEvent;
import com.fooddelivery.payment.event.PaymentProcessedEvent;
import com.fooddelivery.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Simulates payment processing via ABA / WING / Cash.
 * In production, each method delegates to the actual payment gateway SDK.
 *
 * Saga role: consumes order.created → processes payment → publishes payment.processed
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private static final String PAYMENT_PROCESSED_TOPIC = "payment.processed";

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public void processPayment(OrderCreatedEvent orderEvent) {
        // Idempotency: skip if already processed
        if (paymentRepository.findByOrderId(orderEvent.getOrderId()).isPresent()) {
            log.warn("Payment for order {} already exists, skipping", orderEvent.getOrderId());
            return;
        }

        Payment payment = Payment.builder()
                .orderId(orderEvent.getOrderId())
                .customerId(orderEvent.getCustomerId())
                .amount(orderEvent.getTotalAmount())
                .paymentMethod(orderEvent.getPaymentMethod())
                .status(PaymentStatus.PROCESSING)
                .build();

        payment = paymentRepository.save(payment);

        // Simulate gateway call
        boolean success = simulateGatewayCall(orderEvent.getPaymentMethod(), orderEvent.getTotalAmount());
        String transactionId = success ? UUID.randomUUID().toString() : null;
        String failureReason = success ? null : "Insufficient funds";

        payment.setStatus(success ? PaymentStatus.SUCCESS : PaymentStatus.FAILED);
        payment.setTransactionId(transactionId);
        payment.setFailureReason(failureReason);
        paymentRepository.save(payment);

        log.info("Payment for order {} processed: {} — txId: {}", orderEvent.getOrderId(), success, transactionId);

        // SAGA: publish result back to order-service
        PaymentProcessedEvent result = PaymentProcessedEvent.builder()
                .orderId(orderEvent.getOrderId())
                .customerId(orderEvent.getCustomerId())
                .paymentId(String.valueOf(payment.getId()))
                .success(success)
                .failureReason(failureReason)
                .processedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(PAYMENT_PROCESSED_TOPIC, String.valueOf(orderEvent.getOrderId()), result);
    }

    public Payment getPaymentByOrderId(Long orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found for order: " + orderId));
    }

    private boolean simulateGatewayCall(String method, java.math.BigDecimal amount) {
        // Simulate 90% success rate — replace with real SDK call
        return Math.random() > 0.1;
    }
}
