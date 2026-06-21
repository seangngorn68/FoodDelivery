package com.fooddelivery.user.service;

import com.fooddelivery.user.dto.AuthResponse;
import com.fooddelivery.user.dto.LoginRequest;
import com.fooddelivery.user.dto.RegisterRequest;
import com.fooddelivery.user.entity.User;
import com.fooddelivery.user.repository.UserRepository;
import com.fooddelivery.user.security.KeycloakAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final KeycloakAdminService keycloakAdminService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered: " + request.getEmail());
        }

        String keycloakId = keycloakAdminService.createUser(request);

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .role(request.getRole())
                .keycloakId(keycloakId)
                .build();
        user = userRepository.save(user);

        Map<String, Object> tokens = keycloakAdminService.getToken(request.getEmail(), request.getPassword());
        return toAuthResponse(user, tokens);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Map<String, Object> tokens = keycloakAdminService.getToken(request.getEmail(), request.getPassword());
        return toAuthResponse(user, tokens);
    }

    public AuthResponse refresh(String refreshToken) {
        Map<String, Object> tokens = keycloakAdminService.refreshToken(refreshToken);
        String email = extractEmailFromToken((String) tokens.get("access_token"));
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return toAuthResponse(user, tokens);
    }

    private String extractEmailFromToken(String token) {
        try {
            String payload = token.split("\\.")[1];
            int padding = (4 - payload.length() % 4) % 4;
            payload += "=".repeat(padding);
            String decoded = new String(java.util.Base64.getUrlDecoder().decode(payload));
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> claims = mapper.readValue(decoded, java.util.Map.class);
            return (String) claims.get("email");
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to extract email from token");
        }
    }

    public User getProfile(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
    }

    private AuthResponse toAuthResponse(User user, Map<String, Object> tokens) {
        return AuthResponse.builder()
                .accessToken((String) tokens.get("access_token"))
                .refreshToken((String) tokens.get("refresh_token"))
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }
}
