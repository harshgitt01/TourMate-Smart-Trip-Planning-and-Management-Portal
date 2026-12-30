package com.travel.catalog.config;

import com.travel.common.JwtService;
import com.travel.common.SecuritySupport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        return SecuritySupport.stateless(http, jwtService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/destinations/**", "/api/packages/**").permitAll()
                        // Checked against the shared service key in InventoryController.
                        .requestMatchers("/internal/**", "/error").permitAll()
                        .anyRequest().hasRole("ADMIN"))
                .build();
    }
}
