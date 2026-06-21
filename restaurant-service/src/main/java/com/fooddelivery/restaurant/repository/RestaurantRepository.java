package com.fooddelivery.restaurant.repository;

import com.fooddelivery.restaurant.entity.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    List<Restaurant> findByIsOpenTrue();
    List<Restaurant> findByCategoryIgnoreCase(String category);
    List<Restaurant> findByNameContainingIgnoreCase(String name);
    List<Restaurant> findByOwnerId(String ownerId);
}
