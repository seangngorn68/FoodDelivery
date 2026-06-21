package com.fooddelivery.order.service;

import com.fooddelivery.order.client.RestaurantClient;
import com.fooddelivery.order.dto.CreateOrderRequest;
import com.fooddelivery.order.dto.OrderStatusUpdate;
import com.fooddelivery.order.entity.Order;
import com.fooddelivery.order.entity.OrderItem;
import com.fooddelivery.order.entity.OrderStatus;
import com.fooddelivery.order.event.OrderCreatedEvent;
import com.fooddelivery.order.event.OrderStatusChangedEvent;
import com.fooddelivery.order.event.PaymentProcessedEvent;
import com.fooddelivery.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private static final String ORDER_CREATED_TOPIC        = "order.created";
    private static final String ORDER_STATUS_CHANGED_TOPIC = "order.status.changed";

    private final OrderRepository orderRepository;
    private final RestaurantClient restaurantClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public Order createOrder(String customerId, String customerEmail, CreateOrderRequest request) {
        RestaurantClient.RestaurantDto restaurant = restaurantClient.getRestaurant(request.getRestaurantId());
        Map<Long, RestaurantClient.MenuItemDto> menuMap = restaurantClient.getMenu(request.getRestaurantId())
                .stream().collect(Collectors.toMap(RestaurantClient.MenuItemDto::getId, m -> m));

        List<OrderItem> items = request.getItems().stream().map(req -> {
            RestaurantClient.MenuItemDto menuItem = menuMap.get(req.getMenuItemId());
            if (menuItem == null || !menuItem.getIsAvailable()) {
                throw new IllegalArgumentException("Menu item unavailable: " + req.getMenuItemId());
            }
            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(req.getQuantity()));
            return OrderItem.builder()
                    .menuItemId(req.getMenuItemId())
                    .menuItemName(menuItem.getName())
                    .quantity(req.getQuantity())
                    .unitPrice(menuItem.getPrice())
                    .subtotal(subtotal)
                    .build();
        }).collect(Collectors.toList());

        BigDecimal total = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .customerId(customerId)
                .customerEmail(customerEmail)
                .restaurantId(request.getRestaurantId())
                .restaurantName(restaurant.getName())
                .status(OrderStatus.PENDING)
                .totalAmount(total)
                .deliveryAddress(request.getDeliveryAddress())
                .notes(request.getNotes())
                .paymentMethod(request.getPaymentMethod())
                .build();

        items.forEach(item -> item.setOrder(order));
        order.setItems(items);

        Order saved = orderRepository.save(order);
        log.info("Order {} created for customer {} — total: {}", saved.getId(), customerId, total);

        // SAGA STEP 1: transition to PAYMENT_PROCESSING and publish to payment-service
        OrderStatus previous = saved.getStatus();
        saved.setStatus(OrderStatus.PAYMENT_PROCESSING);
        orderRepository.save(saved);
        broadcastStatusChange(saved, previous);

        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(saved.getId())
                .customerId(customerId)
                .restaurantId(request.getRestaurantId())
                .restaurantName(restaurant.getName())
                .totalAmount(total)
                .paymentMethod(request.getPaymentMethod())
                .deliveryAddress(request.getDeliveryAddress())
                .customerEmail(customerEmail)
                .createdAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(ORDER_CREATED_TOPIC, String.valueOf(saved.getId()), event);
        log.info("Published OrderCreatedEvent for order {}", saved.getId());

        return saved;
    }

    /**
     * SAGA STEP 2 — compensating or confirming action driven by payment result.
     */
    @Transactional
    public void handlePaymentResult(PaymentProcessedEvent event) {
        Order order = orderRepository.findById(event.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + event.getOrderId()));

        OrderStatus previous = order.getStatus();
        if (event.isSuccess()) {
            order.setStatus(OrderStatus.CONFIRMED);
            log.info("Order {} confirmed after payment {}", order.getId(), event.getPaymentId());
        } else {
            order.setStatus(OrderStatus.PAYMENT_FAILED);
            log.warn("Order {} payment failed: {}", order.getId(), event.getFailureReason());
        }
        orderRepository.save(order);
        broadcastStatusChange(order, previous);
    }

    public Order getOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
    }

    public List<Order> getCustomerOrders(String customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<Order> getRestaurantOrders(Long restaurantId) {
        return orderRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId);
    }

    @Transactional
    public Order updateStatus(Long orderId, OrderStatus status) {
        Order order = getOrderById(orderId);
        OrderStatus previous = order.getStatus();
        order.setStatus(status);
        Order saved = orderRepository.save(order);
        broadcastStatusChange(saved, previous);
        return saved;
    }

    /**
     * Pushes a status update to the WebSocket topic for this order and publishes
     * an OrderStatusChangedEvent to Kafka so notification-service can alert the customer.
     */
    private void broadcastStatusChange(Order order, OrderStatus previous) {
        OrderStatusUpdate update = OrderStatusUpdate.builder()
                .orderId(order.getId())
                .status(order.getStatus().name())
                .previousStatus(previous.name())
                .updatedAt(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSend("/topic/orders/" + order.getId(), update);
        log.info("WebSocket broadcast for order {} → {}", order.getId(), order.getStatus());

        OrderStatusChangedEvent changedEvent = OrderStatusChangedEvent.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .customerEmail(order.getCustomerEmail())
                .restaurantName(order.getRestaurantName())
                .previousStatus(previous)
                .newStatus(order.getStatus())
                .changedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(ORDER_STATUS_CHANGED_TOPIC, String.valueOf(order.getId()), changedEvent);
    }
}
