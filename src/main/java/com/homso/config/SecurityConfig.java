package com.homso.config;

import com.homso.security.JwtAuthenticationFilter;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    // ==========================================
    // PASSWORD ENCODER
    // ==========================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    // ==========================================
    // SECURITY FILTER CHAIN
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http

            // ==========================================
            // CSRF CONFIGURATION
            // ==========================================

            .csrf(csrf -> csrf.disable())

            // ==========================================
            // CORS CONFIGURATION
            // ==========================================

            .cors(cors -> cors.configurationSource(
                    corsConfigurationSource()))

            // ==========================================
            // SESSION MANAGEMENT
            // ==========================================

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))

            // ==========================================
            // EXCEPTION HANDLING
            // ==========================================

            .exceptionHandling(exception -> exception

                .authenticationEntryPoint(
                    (request, response, authException) -> {

                        response.sendError(
                                HttpStatus.UNAUTHORIZED.value(),
                                "Authentication required");
                    })

                .accessDeniedHandler(
                    (request, response, accessDeniedException) -> {

                        response.sendError(
                                HttpStatus.FORBIDDEN.value(),
                                "Access denied");
                    })
            )

            // ==========================================
            // API AUTHORIZATION
            // ==========================================

            .authorizeHttpRequests(auth -> auth

                // ======================================
                // PUBLIC HTML TESTING PAGES
                // ======================================

                .requestMatchers(
                    HttpMethod.GET,
                    "/homso-websocket-test.html",
                    "/homso-payment-test.html"
                ).permitAll()

                // ======================================
                // WEBSOCKET ENDPOINTS
                // ======================================

                // WebSocket handshake is public.
                // STOMP CONNECT authentication must
                // be enforced separately.

                .requestMatchers(
                    "/ws",
                    "/ws/**"
                ).permitAll()

                // ======================================
                // PUBLIC AUTHENTICATION APIs
                // ======================================

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register/patient",
                    "/api/auth/register/rider",
                    "/api/auth/login"
                ).permitAll()

                // ======================================
                // SWAGGER / OPENAPI
                // ======================================

                .requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**"
                ).permitAll()

                // ======================================
                // PAYMENT APIs - PATIENT
                // ======================================

                // Patient can view their own bill.

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/payments/pickup/*/bill",
                    "/api/payments/mine"
                ).hasRole("PATIENT")

                // Patient can select cash payment.

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/payments/pickup/*/cash"
                ).hasRole("PATIENT")

                // Patient can create Razorpay order.

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/payments/pickup/*/online/order"
                ).hasRole("PATIENT")

                // Patient can submit Razorpay
                // payment verification details.

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/payments/pickup/*/online/verify"
                ).hasRole("PATIENT")

                // ======================================
                // PAYMENT APIs - ADMIN
                // ======================================

                // Only ADMIN can confirm
                // collected cash payments.

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/payments/admin/pickup/*/confirm-cash"
                ).hasRole("ADMIN")

                // ======================================
                // ALL OTHER PAYMENT APIs
                // ======================================

                // Prevent access to unlisted payment
                // endpoints until explicitly authorized.

                .requestMatchers(
                    "/api/payments/**"
                ).denyAll()

                // ======================================
                // ADMIN APIs
                // ======================================

                .requestMatchers(
                    "/api/admin/**"
                ).hasRole("ADMIN")

                // ======================================
                // RIDER APIs
                // ======================================

                .requestMatchers(
                    "/api/rider/**"
                ).hasRole("RIDER")

                // ======================================
                // PATIENT APIs
                // ======================================

                .requestMatchers(
                    "/api/patient/**"
                ).hasRole("PATIENT")

                // ======================================
                // EXISTING SHARED ROUTES
                // ======================================

                .requestMatchers(
                    "/api/riders/**"
                ).authenticated()

                .requestMatchers(
                    "/api/appointments/**"
                ).authenticated()

                .requestMatchers(
                    "/api/pickup-requests/**"
                ).authenticated()

                // ======================================
                // EVERYTHING ELSE
                // ======================================

                .anyRequest().authenticated()
            )

            // ==========================================
            // JWT AUTHENTICATION FILTER
            // ==========================================

            .addFilterBefore(
                jwtFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    // ==========================================
    // CORS CONFIGURATION
    // ==========================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        // Angular frontend

        configuration.setAllowedOrigins(
                List.of("http://localhost:4200"));

        // Allowed HTTP methods

        configuration.setAllowedMethods(
                List.of(
                    "GET",
                    "POST",
                    "PUT",
                    "PATCH",
                    "DELETE",
                    "OPTIONS"
                ));

        // Allowed request headers

        configuration.setAllowedHeaders(
                List.of(
                    "Authorization",
                    "Content-Type",
                    "Accept"
                ));

        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration);

        return source;
    }

    // ==========================================
    // AUTHENTICATION MANAGER
    // ==========================================

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {

        return configuration.getAuthenticationManager();
    }
}