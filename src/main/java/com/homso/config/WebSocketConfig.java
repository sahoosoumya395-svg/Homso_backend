package com.homso.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import com.homso.security.WebSocketJwtAuthInterceptor;
import com.homso.security.WebSocketSubscriptionInterceptor;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final WebSocketJwtAuthInterceptor jwtAuthInterceptor;

    private final WebSocketSubscriptionInterceptor subscriptionInterceptor;

    // ==========================================
    // 1. MESSAGE BROKER CONFIGURATION
    // ==========================================

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry registry) {

        registry.enableSimpleBroker("/queue");

        registry.setApplicationDestinationPrefixes("/app");

        registry.setUserDestinationPrefix("/user");
    }

    // ==========================================
    // 2. WEBSOCKET ENDPOINT
    // ==========================================

    @Override
    public void registerStompEndpoints(
            StompEndpointRegistry registry) {

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(
                        "http://localhost:4200",
                        "http://localhost:8082"
                );
    }

    // ==========================================
    // 3. INBOUND CHANNEL SECURITY
    // ==========================================

    @Override
    public void configureClientInboundChannel(
            ChannelRegistration registration) {

        registration.interceptors(
                jwtAuthInterceptor,
                subscriptionInterceptor
        );
    }
}