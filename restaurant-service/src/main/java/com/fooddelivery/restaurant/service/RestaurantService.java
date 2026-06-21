package com.fooddelivery.restaurant.service;

import com.fooddelivery.restaurant.dto.ReviewRequest;
import com.fooddelivery.restaurant.dto.ReviewResponse;
import com.fooddelivery.restaurant.entity.MenuItem;
import com.fooddelivery.restaurant.entity.Restaurant;
import com.fooddelivery.restaurant.entity.Review;
import com.fooddelivery.restaurant.repository.MenuItemRepository;
import com.fooddelivery.restaurant.repository.RestaurantRepository;
import com.fooddelivery.restaurant.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final ReviewRepository reviewRepository;

    public List<Restaurant> getAllOpen() {
        return restaurantRepository.findByIsOpenTrue();
    }

    public Restaurant getById(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Restaurant not found: " + id));
    }

    public List<Restaurant> searchByName(String name) {
        return restaurantRepository.findByNameContainingIgnoreCase(name);
    }

    @Transactional
    public Restaurant create(Restaurant restaurant) {
        return restaurantRepository.save(restaurant);
    }

    @Transactional
    public Restaurant update(Long id, Restaurant updated) {
        Restaurant existing = getById(id);
        existing.setName(updated.getName());
        existing.setDescription(updated.getDescription());
        existing.setAddress(updated.getAddress());
        existing.setPhone(updated.getPhone());
        existing.setCategory(updated.getCategory());
        existing.setDeliveryFee(updated.getDeliveryFee());
        existing.setDeliveryTimeMinutes(updated.getDeliveryTimeMinutes());
        existing.setIsOpen(updated.getIsOpen());
        return restaurantRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        restaurantRepository.deleteById(id);
    }

    // ── Menu Items ─────────────────────────────────────────────────────────────

    public List<MenuItem> getMenu(Long restaurantId) {
        return menuItemRepository.findByRestaurantIdAndIsAvailableTrue(restaurantId);
    }

    @Transactional
    public MenuItem addMenuItem(Long restaurantId, MenuItem item) {
        Restaurant restaurant = getById(restaurantId);
        item.setRestaurant(restaurant);
        return menuItemRepository.save(item);
    }

    @Transactional
    public MenuItem updateMenuItem(Long itemId, MenuItem updated) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found: " + itemId));
        item.setName(updated.getName());
        item.setDescription(updated.getDescription());
        item.setPrice(updated.getPrice());
        item.setCategory(updated.getCategory());
        item.setIsAvailable(updated.getIsAvailable());
        return menuItemRepository.save(item);
    }

    @Transactional
    public void deleteMenuItem(Long itemId) {
        menuItemRepository.deleteById(itemId);
    }

    // ── Reviews ────────────────────────────────────────────────────────────────

    public List<ReviewResponse> getReviews(Long restaurantId) {
        return reviewRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ReviewResponse addReview(Long restaurantId, String customerId, ReviewRequest req) {
        if (reviewRepository.findByRestaurantIdAndOrderId(restaurantId, req.getOrderId()).isPresent()) {
            throw new IllegalStateException("You have already reviewed this order.");
        }
        if (req.getRating() < 1 || req.getRating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }

        Review review = Review.builder()
                .restaurantId(restaurantId)
                .customerId(customerId)
                .customerName(req.getCustomerName())
                .orderId(req.getOrderId())
                .rating(req.getRating())
                .comment(req.getComment())
                .build();

        ReviewResponse saved = toResponse(reviewRepository.save(review));
        updateRestaurantRating(restaurantId);
        return saved;
    }

    private void updateRestaurantRating(Long restaurantId) {
        reviewRepository.findAverageRatingByRestaurantId(restaurantId).ifPresent(avg -> {
            Restaurant r = getById(restaurantId);
            r.setRating(Math.round(avg * 10.0) / 10.0);
            restaurantRepository.save(r);
        });
    }

    private ReviewResponse toResponse(Review r) {
        return ReviewResponse.builder()
                .id(r.getId())
                .restaurantId(r.getRestaurantId())
                .orderId(r.getOrderId())
                .customerId(r.getCustomerId())
                .customerName(r.getCustomerName())
                .rating(r.getRating())
                .comment(r.getComment())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
