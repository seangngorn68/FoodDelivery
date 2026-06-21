package com.fooddelivery.notification.consumer;

import com.fooddelivery.notification.event.OrderCreatedEvent;
import com.fooddelivery.notification.event.OrderStatusChangedEvent;
import com.fooddelivery.notification.event.PaymentProcessedEvent;
import com.fooddelivery.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Subscribes to ALL domain events and sends the appropriate notifications.
 * This service is a pure consumer — it never publishes events.
 * Adding a new notification is O(1): add a @KafkaListener, no other service changes.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "order.created",
            groupId = "notification-service-group",
            containerFactory = "orderCreatedListenerFactory"
    )
    public void onOrderCreated(OrderCreatedEvent event, Acknowledgment ack) {
        log.info("Notification: order created #{}", event.getOrderId());
        try {
            notificationService.notifyOrderCreated(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to send order-created notification: {}", e.getMessage());
        }
    }

    @KafkaListener(
            topics = "payment.processed",
            groupId = "notification-service-group",
            containerFactory = "paymentProcessedListenerFactory"
    )
    public void onPaymentProcessed(PaymentProcessedEvent event, Acknowledgment ack) {
        log.info("Notification: payment processed for order #{} success={}", event.getOrderId(), event.isSuccess());
        try {
            if (event.isSuccess()) {
                notificationService.notifyPaymentSuccess(event);
            } else {
                notificationService.notifyPaymentFailed(event);
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to send payment notification: {}", e.getMessage());
        }
    }

    @KafkaListener(
            topics = "order.status.changed",
            groupId = "notification-service-group",
            containerFactory = "orderStatusChangedListenerFactory"
    )
    public void onOrderStatusChanged(OrderStatusChangedEvent event, Acknowledgment ack) {
        log.info("Notification: order #{} status {} → {}", event.getOrderId(), event.getPreviousStatus(), event.getNewStatus());
        try {
            notificationService.notifyStatusChanged(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to send status-change notification for order #{}: {}", event.getOrderId(), e.getMessage());
        }
    }
}
