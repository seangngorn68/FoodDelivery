package com.fooddelivery.restaurant.dto;

import lombok.Data;

@Data
public class ReviewRequest {
    private Long orderId;
    private Integer rating;  // 1-5
    private String comment;
    private String customerName;
}
