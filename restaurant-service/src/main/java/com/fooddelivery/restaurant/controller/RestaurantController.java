package com.fooddelivery.restaurant.controller;

import com.fooddelivery.restaurant.dto.ReviewRequest;
import com.fooddelivery.restaurant.dto.ReviewResponse;
import com.fooddelivery.restaurant.entity.MenuItem;
import com.fooddelivery.restaurant.entity.Restaurant;
import com.fooddelivery.restaurant.service.RestaurantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;

    @GetMapping
    public ResponseEntity<List<Restaurant>> listOpen() {
        return ResponseEntity.ok(restaurantService.getAllOpen());
    }

    @GetMapping("/search")
    public ResponseEntity<List<Restaurant>> search(@RequestParam String name) {
        return ResponseEntity.ok(restaurantService.searchByName(name));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Restaurant> getById(@PathVariable Long id) {
        return ResponseEntity.ok(restaurantService.getById(id));
    }

    @PostMapping
    public ResponseEntity<Restaurant> create(
            @RequestBody Restaurant restaurant,
            @RequestHeader("X-User-Id") String ownerId) {
        restaurant.setOwnerId(ownerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantService.create(restaurant));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Restaurant> update(@PathVariable Long id, @RequestBody Restaurant restaurant) {
        return ResponseEntity.ok(restaurantService.update(id, restaurant));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        restaurantService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── Menu Item endpoints ─────────────────────────────────────────────────────

    @GetMapping("/{restaurantId}/menu")
    public ResponseEntity<List<MenuItem>> getMenu(@PathVariable Long restaurantId) {
        return ResponseEntity.ok(restaurantService.getMenu(restaurantId));
    }

    @PostMapping("/{restaurantId}/menu")
    public ResponseEntity<MenuItem> addMenuItem(
            @PathVariable Long restaurantId,
            @RequestBody MenuItem item) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantService.addMenuItem(restaurantId, item));
    }

    @PutMapping("/menu/{itemId}")
    public ResponseEntity<MenuItem> updateMenuItem(
            @PathVariable Long itemId,
            @RequestBody MenuItem item) {
        return ResponseEntity.ok(restaurantService.updateMenuItem(itemId, item));
    }

    @DeleteMapping("/menu/{itemId}")
    public ResponseEntity<Void> deleteMenuItem(@PathVariable Long itemId) {
        restaurantService.deleteMenuItem(itemId);
        return ResponseEntity.noContent().build();
    }

    // ── Reviews ─────────────────────────────────────────────────────────────────

    @GetMapping("/{restaurantId}/reviews")
    public ResponseEntity<List<ReviewResponse>> getReviews(@PathVariable Long restaurantId) {
        return ResponseEntity.ok(restaurantService.getReviews(restaurantId));
    }

    @PostMapping("/{restaurantId}/reviews")
    public ResponseEntity<ReviewResponse> addReview(
            @PathVariable Long restaurantId,
            @RequestBody ReviewRequest request,
            @RequestHeader("X-User-Id") String customerId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(restaurantService.addReview(restaurantId, customerId, request));
    }
}
