package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.homso.event.RiderLocationEventListener;
import com.homso.event.RiderLocationUpdatedEvent;
import com.homso.service.RiderLocationNotificationService;

@ExtendWith(MockitoExtension.class)
class RiderLocationEventListenerTest {

    @Mock
    private RiderLocationNotificationService notificationService;

    @InjectMocks
    private RiderLocationEventListener eventListener;

    private RiderLocationUpdatedEvent event;

    @BeforeEach
    void setUp() {

        event = new RiderLocationUpdatedEvent(
                5L,
                20.2961,
                85.8245,
                LocalDateTime.now()
        );
    }

    // ==========================================
    // TEST 1: EVENT FORWARDED SUCCESSFULLY
    // ==========================================

    @Test
    void shouldForwardEventToNotificationService() {

        eventListener.handleLocationUpdate(event);

        verify(notificationService, times(1))
                .sendLocationNotification(event);
    }

    // ==========================================
    // TEST 2: NOTIFICATION FAILURE HANDLED
    // ==========================================

    @Test
    void shouldHandleNotificationServiceException() {

        doThrow(
            new RuntimeException("WebSocket notification failed")
        ).when(notificationService)
         .sendLocationNotification(event);

        assertDoesNotThrow(() -> {
            eventListener.handleLocationUpdate(event);
        });

        verify(notificationService, times(1))
                .sendLocationNotification(event);
    }

    // ==========================================
    // TEST 3: EVENT PROCESSED ONLY ONCE
    // ==========================================

    @Test
    void shouldProcessEventExactlyOnce() {

        eventListener.handleLocationUpdate(event);

        verify(notificationService, times(1))
                .sendLocationNotification(event);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 4: EVENT DATA PRESERVED
    // ==========================================

    @Test
    void shouldPreserveLocationEventData() {

        eventListener.handleLocationUpdate(event);

        verify(notificationService).sendLocationNotification(
                argThat(receivedEvent ->

                    receivedEvent.riderId().equals(5L)

                    && receivedEvent.latitude().equals(20.2961)

                    && receivedEvent.longitude().equals(85.8245)

                    && receivedEvent.updatedAt()
                            .equals(event.updatedAt())
                )
        );
    }

    // ==========================================
    // TEST 5: ANOTHER RIDER EVENT
    // ==========================================

    @Test
    void shouldProcessDifferentRiderEvent() {

        RiderLocationUpdatedEvent anotherEvent =
                new RiderLocationUpdatedEvent(
                    10L,
                    21.2514,
                    81.6296,
                    LocalDateTime.now()
                );

        eventListener.handleLocationUpdate(anotherEvent);

        verify(notificationService, times(1))
                .sendLocationNotification(anotherEvent);
    }
}