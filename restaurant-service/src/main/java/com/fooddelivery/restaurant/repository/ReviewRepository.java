package com.fooddelivery.restaurant.repository;

import com.fooddelivery.restaurant.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByRestaurantIdOrderByCreatedAtDesc(Long restaurantId);

    Optional<Review> findByRestaurantIdAndOrderId(Long restaurantId, Long orderId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.restaurantId = :restaurantId")
    Optional<Double> findAverageRatingByRestaurantId(Long restaurantId);
}
