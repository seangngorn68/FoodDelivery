package com.fooddelivery.notification.service;

import com.fooddelivery.notification.event.OrderCreatedEvent;
import com.fooddelivery.notification.event.OrderStatusChangedEvent;
import com.fooddelivery.notification.event.PaymentProcessedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Sends notifications via Telegram Bot API or SMS.
 *
 * To wire up Telegram: inject TelegramBotClient and call sendMessage().
 * For SMS in Cambodia: use Cellcard / Smart SMS gateway APIs.
 * Here we log to simulate — replace the log statements with real API calls.
 */
@Service
@Slf4j
public class NotificationService {

    public void notifyOrderCreated(OrderCreatedEvent event) {
        String message = String.format(
                "🛒 Order #%d placed!\nRestaurant: %s\nTotal: $%.2f\nPayment: %s\nDelivery to: %s",
                event.getOrderId(),
                event.getRestaurantName(),
                event.getTotalAmount(),
                event.getPaymentMethod(),
                event.getDeliveryAddress()
        );
        sendToUser(event.getCustomerEmail(), message);
        log.info("[NOTIFICATION] Order created — customer: {} order: {}", event.getCustomerEmail(), event.getOrderId());
    }

    public void notifyPaymentSuccess(PaymentProcessedEvent event) {
        String message = String.format(
                "✅ Payment confirmed for Order #%d!\nTransaction ID: %s\nYour food is being prepared.",
                event.getOrderId(),
                event.getPaymentId()
        );
        sendToCustomer(event.getCustomerId(), message);
        log.info("[NOTIFICATION] Payment success — order: {} txId: {}", event.getOrderId(), event.getPaymentId());
    }

    public void notifyPaymentFailed(PaymentProcessedEvent event) {
        String message = String.format(
                "❌ Payment failed for Order #%d.\nReason: %s\nPlease try again.",
                event.getOrderId(),
                event.getFailureReason()
        );
        sendToCustomer(event.getCustomerId(), message);
        log.warn("[NOTIFICATION] Payment failed — order: {} reason: {}", event.getOrderId(), event.getFailureReason());
    }

    public void notifyStatusChanged(OrderStatusChangedEvent event) {
        String label = switch (event.getNewStatus()) {
            case "PREPARING"        -> "Your order is being prepared by " + event.getRestaurantName() + ".";
            case "OUT_FOR_DELIVERY" -> "Your order is on the way! Hang tight.";
            case "DELIVERED"        -> "Your order has been delivered. Enjoy your meal!";
            case "CANCELLED"        -> "Your order #" + event.getOrderId() + " has been cancelled.";
            default -> "Your order #" + event.getOrderId() + " status: " + event.getNewStatus();
        };

        String message = String.format("Order #%d update: %s", event.getOrderId(), label);
        sendToCustomer(event.getCustomerId(), message);
        log.info("[NOTIFICATION] Status changed order #{} → {}", event.getOrderId(), event.getNewStatus());
    }

    private void sendToUser(String email, String message) {
        // TODO: integrate Telegram Bot API or email provider
        log.info("[EMAIL/TELEGRAM → {}]: {}", email, message);
    }

    private void sendToCustomer(String customerId, String message) {
        // TODO: look up user's phone/Telegram chat_id from user-service, then send
        log.info("[PUSH → userId={}]: {}", customerId, message);
    }
}
