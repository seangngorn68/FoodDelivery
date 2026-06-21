package com.fooddelivery.order.dto;

import com.fooddelivery.order.entity.OrderItem;
import java.math.BigDecimal;

public record OrderItemResponse(
    Long id,
    Long menuItemId,
    String menuItemName,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal subtotal
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
            item.getId(),
            item.getMenuItemId(),
            item.getMenuItemName(),
            item.getQuantity(),
            item.getUnitPrice(),
            item.getSubtotal()
        );
    }
}
