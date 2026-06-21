package com.fooddelivery.gateway.filter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

@Component
public class JwtAuthFilter extends AbstractGatewayFilterFactory<JwtAuthFilter.Config> {

    @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}")
    private String jwkSetUri;

    private ReactiveJwtDecoder jwtDecoder;

    public JwtAuthFilter() {
        super(Config.class);
    }

    @PostConstruct
    public void init() {
        jwtDecoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onError(exchange, HttpStatus.UNAUTHORIZED);
            }

            String token = authHeader.substring(7);
            return jwtDecoder.decode(token)
                    .flatMap(jwt -> {
                        String userId = jwt.getSubject();
                        String email  = jwt.getClaimAsString("email");
                        String role   = extractRole(jwt.getClaims());

                        ServerHttpRequest mutated = exchange.getRequest().mutate()
                                .header("X-User-Id",    userId != null ? userId : "")
                                .header("X-User-Email", email  != null ? email  : "")
                                .header("X-User-Role",  role   != null ? role   : "")
                                .build();
                        return chain.filter(exchange.mutate().request(mutated).build());
                    })
                    .onErrorResume(e -> {
                        // Only return 401 for JWT validation failures.
                        // Downstream service errors (503, connect refused) must propagate.
                        if (e instanceof BadJwtException) {
                            return onError(exchange, HttpStatus.UNAUTHORIZED);
                        }
                        return Mono.error(e);
                    });
        };
    }

    @SuppressWarnings("unchecked")
    private String extractRole(Map<String, Object> claims) {
        Object realmAccess = claims.get("realm_access");
        if (realmAccess instanceof Map<?, ?> map) {
            Object roles = map.get("roles");
            if (roles instanceof List<?> list) {
                return list.stream()
                        .map(Object::toString)
                        .filter(r -> !r.startsWith("default-roles") && !r.equals("offline_access") && !r.equals("uma_authorization"))
                        .findFirst()
                        .orElse("CUSTOMER");
            }
        }
        return "CUSTOMER";
    }

    private Mono<Void> onError(ServerWebExchange exchange, HttpStatus status) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        return response.setComplete();
    }

    public static class Config {}
}
