package com.fooddelivery.user.security;

import com.fooddelivery.user.dto.RegisterRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class KeycloakAdminService {

    @Value("${keycloak.server-url}")
    private String serverUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.client-secret}")
    private String clientSecret;

    @Value("${keycloak.admin-username}")
    private String adminUsername;

    @Value("${keycloak.admin-password}")
    private String adminPassword;

    private final RestTemplate restTemplate = new RestTemplate();

    private String getAdminToken() {
        String url = serverUrl + "/realms/master/protocol/openid-connect/token";

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("grant_type", "password");
        params.add("client_id", "admin-cli");
        params.add("username", adminUsername);
        params.add("password", adminPassword);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url, new HttpEntity<>(params, headers), Map.class);
        return (String) response.getBody().get("access_token");
    }

    /** Creates a user in Keycloak and returns the new Keycloak user ID. */
    public String createUser(RegisterRequest request) {
        String adminToken = getAdminToken();
        String url = serverUrl + "/admin/realms/" + realm + "/users";

        Map<String, Object> credential = new HashMap<>();
        credential.put("type", "password");
        credential.put("value", request.getPassword());
        credential.put("temporary", false);

        Map<String, Object> body = new HashMap<>();
        body.put("username", request.getEmail());
        body.put("email", request.getEmail());
        body.put("firstName", request.getFullName());
        body.put("enabled", true);
        body.put("emailVerified", true);
        body.put("credentials", List.of(credential));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            ResponseEntity<Void> response = restTemplate.postForEntity(
                    url, new HttpEntity<>(body, headers), Void.class);

            String location = response.getHeaders().getFirst(HttpHeaders.LOCATION);
            if (location == null) throw new IllegalStateException("Keycloak did not return a user location");
            return location.substring(location.lastIndexOf('/') + 1);

        } catch (HttpClientErrorException.Conflict e) {
            throw new IllegalArgumentException("Email already exists in Keycloak: " + request.getEmail());
        }
    }

    /** Gets a Keycloak token using the Resource Owner Password Credentials flow. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getToken(String email, String password) {
        String url = serverUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("grant_type", "password");
        params.add("client_id", clientId);
        params.add("client_secret", clientSecret);
        params.add("username", email);
        params.add("password", password);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    url, new HttpEntity<>(params, headers), Map.class);
            return response.getBody();
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new IllegalArgumentException("Invalid email or password");
        }
    }

    /** Refreshes a Keycloak access token using a refresh token. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> refreshToken(String refreshToken) {
        String url = serverUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("grant_type", "refresh_token");
        params.add("client_id", clientId);
        params.add("client_secret", clientSecret);
        params.add("refresh_token", refreshToken);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        try {
            @SuppressWarnings({"rawtypes", "unchecked"})
            Map<String, Object> body = (Map<String, Object>) restTemplate.postForEntity(
                    url, new HttpEntity<>(params, headers), Map.class).getBody();
            return body;
        } catch (HttpClientErrorException e) {
            throw new IllegalArgumentException("Refresh token expired or invalid");
        }
    }
}
