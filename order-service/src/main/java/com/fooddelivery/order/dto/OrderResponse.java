package com.fooddelivery.order.dto;

import com.fooddelivery.order.entity.Order;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
    Long id,
    String customerId,
    Long restaurantId,
    String restaurantName,
    String status,
    BigDecimal totalAmount,
    String deliveryAddress,
    String notes,
    String paymentMethod,
    List<OrderItemResponse> items,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
            order.getId(),
            order.getCustomerId(),
            order.getRestaurantId(),
            order.getRestaurantName(),
            order.getStatus().name(),
            order.getTotalAmount(),
            order.getDeliveryAddress(),
            order.getNotes(),
            order.getPaymentMethod(),
            order.getItems().stream().map(OrderItemResponse::from).toList(),
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }
}
