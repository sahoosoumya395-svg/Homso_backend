package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import org.springframework.security.access.AccessDeniedException;

import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.UserRepository;
import com.homso.security.JwtUtil;
import com.homso.security.WebSocketJwtAuthInterceptor;
import com.homso.security.WebSocketSubscriptionInterceptor;

@ExtendWith(MockitoExtension.class)
class WebSocketSecurityTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private WebSocketJwtAuthInterceptor jwtInterceptor;

    private WebSocketSubscriptionInterceptor subscriptionInterceptor;

    private User patient;

    @BeforeEach
    void setUp() {

        subscriptionInterceptor =
                new WebSocketSubscriptionInterceptor();

        patient = User.builder()
                .userId(1L)
                .name("Test Patient")
                .email("patient@test.com")
                .role(RoleType.PATIENT)
                .active(true)
                .build();
    }

    // ==========================================
    // 1. VALID JWT AUTHENTICATION
    // ==========================================

    @Test
    void validJwtAuthenticatesPatient() {

        when(jwtUtil.isTokenValid("valid-token"))
                .thenReturn(true);

        when(jwtUtil.extractEmail("valid-token"))
                .thenReturn(patient.getEmail());

        when(jwtUtil.extractRole("valid-token"))
                .thenReturn("PATIENT");

        when(userRepository.findByEmail(patient.getEmail()))
                .thenReturn(Optional.of(patient));

        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(StompCommand.CONNECT);

        accessor.addNativeHeader(
                "Authorization",
                "Bearer valid-token"
        );

        accessor.setLeaveMutable(true);

        Message<byte[]> message =
                MessageBuilder.createMessage(
                        new byte[0],
                        accessor.getMessageHeaders()
                );

        jwtInterceptor.preSend(message, null);

        assertNotNull(accessor.getUser());
        assertEquals(
                patient.getEmail(),
                accessor.getUser().getName()
        );
    }

    // ==========================================
    // 2. MISSING JWT REJECTED
    // ==========================================

    @Test
    void missingJwtIsRejected() {

        Message<byte[]> message =
                createMessage(StompCommand.CONNECT, null);

        assertThrows(
                AccessDeniedException.class,
                () -> jwtInterceptor.preSend(message, null)
        );
    }

    // ==========================================
    // 3. INVALID JWT REJECTED
    // ==========================================

    @Test
    void invalidJwtIsRejected() {

        when(jwtUtil.isTokenValid("invalid-token"))
                .thenReturn(false);

        Message<byte[]> message =
                createMessage(
                        StompCommand.CONNECT,
                        "Bearer invalid-token"
                );

        assertThrows(
                AccessDeniedException.class,
                () -> jwtInterceptor.preSend(message, null)
        );
    }

    // ==========================================
    // 4. INACTIVE USER REJECTED
    // ==========================================

    @Test
    void inactiveUserIsRejected() {

        patient.setActive(false);

        when(jwtUtil.isTokenValid("valid-token"))
                .thenReturn(true);

        when(jwtUtil.extractEmail("valid-token"))
                .thenReturn(patient.getEmail());

        when(jwtUtil.extractRole("valid-token"))
                .thenReturn("PATIENT");

        when(userRepository.findByEmail(patient.getEmail()))
                .thenReturn(Optional.of(patient));

        Message<byte[]> message =
                createMessage(
                        StompCommand.CONNECT,
                        "Bearer valid-token"
                );

        assertThrows(
                AccessDeniedException.class,
                () -> jwtInterceptor.preSend(message, null)
        );
    }

    // ==========================================
    // 5. PATIENT SUBSCRIPTION ALLOWED
    // ==========================================

    @Test
    void patientCanSubscribeToJourneyQueue() {

        Message<byte[]> message =
                createAuthenticatedSubscription(
                        RoleType.PATIENT,
                        "/user/queue/journey"
                );

        assertDoesNotThrow(
                () -> subscriptionInterceptor.preSend(
                        message,
                        null
                )
        );
    }

    // ==========================================
    // 6. RIDER SUBSCRIPTION REJECTED
    // ==========================================

    @Test
    void riderCannotSubscribeToJourneyQueue() {

        Message<byte[]> message =
                createAuthenticatedSubscription(
                        RoleType.RIDER,
                        "/user/queue/journey"
                );

        assertThrows(
                AccessDeniedException.class,
                () -> subscriptionInterceptor.preSend(
                        message,
                        null
                )
        );
    }

    // ==========================================
    // 7. UNAUTHORIZED DESTINATION REJECTED
    // ==========================================

    @Test
    void unauthorizedDestinationIsRejected() {

        Message<byte[]> message =
                createAuthenticatedSubscription(
                        RoleType.PATIENT,
                        "/topic/all"
                );

        assertThrows(
                AccessDeniedException.class,
                () -> subscriptionInterceptor.preSend(
                        message,
                        null
                )
        );
    }

    // ==========================================
    // 8. CLIENT PUBLISHING REJECTED
    // ==========================================

    @Test
    void clientPublishingIsRejected() {

        Message<byte[]> message =
                createMessage(StompCommand.SEND, null);

        assertThrows(
                AccessDeniedException.class,
                () -> subscriptionInterceptor.preSend(
                        message,
                        null
                )
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private Message<byte[]> createMessage(
            StompCommand command,
            String authorization) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(command);

        if (authorization != null) {
            accessor.addNativeHeader(
                    "Authorization",
                    authorization
            );
        }

        accessor.setLeaveMutable(true);

        return MessageBuilder.createMessage(
                new byte[0],
                accessor.getMessageHeaders()
        );
    }

    private Message<byte[]> createAuthenticatedSubscription(
            RoleType role,
            String destination) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(
                        StompCommand.SUBSCRIBE
                );

        accessor.setDestination(destination);

        accessor.setUser(
                new org.springframework.security.authentication
                        .UsernamePasswordAuthenticationToken(
                                "test@test.com",
                                null,
                                List.of(
                                        new org.springframework.security.core
                                                .authority.SimpleGrantedAuthority(
                                                        "ROLE_" + role.name()
                                                )
                                )
                        )
        );

        accessor.setLeaveMutable(true);

        return MessageBuilder.createMessage(
                new byte[0],
                accessor.getMessageHeaders()
        );
    }
}