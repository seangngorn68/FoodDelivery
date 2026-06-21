package com.fooddelivery.restaurant.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(AbstractHttpConfigurer::disable)
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(new RoleHeaderFilter(), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                // GET is public — anyone can browse restaurants and menus
                .requestMatchers(HttpMethod.GET, "/api/restaurants/**").permitAll()
                // Only RESTAURANT_OWNER role may create, edit, or delete
                .requestMatchers(HttpMethod.POST,   "/api/restaurants/**").hasRole("RESTAURANT_OWNER")
                .requestMatchers(HttpMethod.PUT,    "/api/restaurants/**").hasRole("RESTAURANT_OWNER")
                .requestMatchers(HttpMethod.DELETE, "/api/restaurants/**").hasRole("RESTAURANT_OWNER")
                .anyRequest().authenticated()
            );
        return http.build();
    }
}
