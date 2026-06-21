package com.fooddelivery.order.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {

    @NotNull
    private Long restaurantId;

    @NotEmpty
    private List<OrderItemRequest> items;

    @NotNull
    private String deliveryAddress;

    private String notes;

    @NotNull
    private String paymentMethod; // ABA, WING, CASH

    @Data
    public static class OrderItemRequest {
        @NotNull
        private Long menuItemId;
        @NotNull
        private String menuItemName;
        @NotNull
        private Integer quantity;
    }
}
