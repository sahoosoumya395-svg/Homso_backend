package com.homso.security;

import java.util.List;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.stereotype.Component;

import com.homso.entity.User;
import com.homso.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
@Component
@RequiredArgsConstructor
public class WebSocketJwtAuthInterceptor
        implements ChannelInterceptor {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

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
        // 1. AUTHENTICATE STOMP CONNECT
        // ==========================================

        if (StompCommand.CONNECT.equals(command)) {

            String authorization = accessor
                    .getFirstNativeHeader("Authorization");

            if (authorization == null
                    || !authorization.startsWith("Bearer ")) {

                throw new AccessDeniedException(
                        "WebSocket JWT token is required"
                );
            }

            String token = authorization
                    .substring(7)
                    .trim();

            if (!jwtUtil.isTokenValid(token)) {

                throw new AccessDeniedException(
                        "Invalid or expired WebSocket JWT"
                );
            }

            String email = jwtUtil.extractEmail(token);
            String tokenRole = jwtUtil.extractRole(token);

            User user = userRepository
                    .findByEmail(email)
                    .orElseThrow(() ->
                            new AccessDeniedException(
                                    "WebSocket user not found"
                            )
                    );

            if (!Boolean.TRUE.equals(user.getActive())
                    || user.getRole() == null
                    || !user.getRole().name()
                            .equals(tokenRole)) {

                throw new AccessDeniedException(
                        "WebSocket user is inactive or unauthorized"
                );
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            user.getEmail(),
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(
                                            "ROLE_" + user.getRole().name()
                                    )
                            )
                    );

            accessor.setUser(authentication);

            return message;
        }

        // ==========================================
        // 2. REQUIRE AUTHENTICATED SESSION
        // ==========================================

     // ==========================================
     // 2. REQUIRE AUTHENTICATED SESSION
     // ==========================================

     if (StompCommand.SUBSCRIBE.equals(command)
             || StompCommand.SEND.equals(command)
             || StompCommand.UNSUBSCRIBE.equals(command)) {

         if (!(accessor.getUser()
                 instanceof Authentication authentication)
                 || !authentication.isAuthenticated()) {

             throw new AccessDeniedException(
                     "WebSocket authentication required"
             );
         }
     }
        return message;
    }
}