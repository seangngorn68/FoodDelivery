package com.fooddelivery.order.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

/**
 * Feign client for synchronous calls to restaurant-service.
 * Used only at order creation to validate menu item prices.
 * After the order is created, all cross-service coordination is event-driven.
 */
@FeignClient(name = "restaurant-service", path = "/api")
public interface RestaurantClient {

    @GetMapping("/restaurants/{id}")
    RestaurantDto getRestaurant(@PathVariable Long id);

    @GetMapping("/restaurants/{restaurantId}/menu")
    List<MenuItemDto> getMenu(@PathVariable Long restaurantId);

    @Data @NoArgsConstructor @AllArgsConstructor
    class RestaurantDto {
        private Long id;
        private String name;
        private Double deliveryFee;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    class MenuItemDto {
        private Long id;
        private String name;
        private BigDecimal price;
        private Boolean isAvailable;
    }
}
