package com.homso.security;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;

import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;

import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Component;

@Component
public class WebSocketSubscriptionInterceptor
        implements ChannelInterceptor {

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        // ==========================================
        // 1. AUTHORIZE SUBSCRIPTIONS
        // ==========================================

        if (StompCommand.SUBSCRIBE.equals(command)) {

            if (!(accessor.getUser()
                    instanceof Authentication authentication)
                    || !authentication.isAuthenticated()) {

                throw new AccessDeniedException(
                        "WebSocket authentication required"
                );
            }

            String destination = accessor.getDestination();

            boolean allowedDestination =
                    "/user/queue/journey".equals(destination)
                    || "/user/queue/rider-location".equals(destination);

            if (!allowedDestination) {

                throw new AccessDeniedException(
                        "Subscription destination is not allowed"
                );
            }

            boolean isPatient = authentication
                    .getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            "ROLE_PATIENT".equals(
                                    authority.getAuthority()
                            )
                    );

            if (!isPatient) {

                throw new AccessDeniedException(
                        "Only patients can subscribe to notifications"
                );
            }
        }

        // ==========================================
        // 2. BLOCK CLIENT MESSAGE PUBLISHING
        // ==========================================

        if (StompCommand.SEND.equals(command)) {

            throw new AccessDeniedException(
                    "Client WebSocket message publishing is disabled"
            );
        }

        return message;
    }
}