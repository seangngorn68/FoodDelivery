package com.fooddelivery.order.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Broadcast over WebSocket to /topic/orders/{orderId} on every status transition. */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OrderStatusUpdate {
    private Long orderId;
    private String status;
    private String previousStatus;
    private LocalDateTime updatedAt;
}
