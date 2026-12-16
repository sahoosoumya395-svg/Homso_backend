package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.test.context.ActiveProfiles;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.homso.dto.JourneyNotificationDto;
import com.homso.enums.PickupJourneyStatus;
import com.homso.event.JourneyStatusChangedEvent;
@SpringBootTest
@ActiveProfiles("test")
class JourneyNotificationIntegrationTest {
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;

    private TransactionTemplate transactionTemplate;

    private static final Long PICKUP_ID = 101L;
    private static final Long PATIENT_ID = 201L;

    private static final String PATIENT_EMAIL =
            "patient@test.com";

    private static final String JOURNEY_DESTINATION =
            "/queue/journey";

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        transactionTemplate =
                new TransactionTemplate(transactionManager);

        reset(messagingTemplate);
    }

    // ==========================================
    // 1. RIDER ASSIGNED NOTIFICATION
    // ==========================================

    @Test
    void shouldNotifyPatientAfterRiderAssignedCommit() {

        JourneyStatusChangedEvent event =
                createEvent(
                        PickupJourneyStatus.RIDER_ASSIGNED,
                        "A rider has accepted your pickup request"
                );

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishEvent(event);

            // No notification before commit
            verifyNoInteractions(messagingTemplate);
        });

        verify(
                messagingTemplate,
                times(1)
        ).convertAndSendToUser(
                eq(PATIENT_EMAIL),
                eq(JOURNEY_DESTINATION),
                argThat(payload -> {

                    if (!(payload instanceof JourneyNotificationDto dto)) {
                        return false;
                    }

                    return PICKUP_ID.equals(
                            dto.getPickupRequestId()
                    )
                            && dto.getJourneyStatus()
                            == PickupJourneyStatus.RIDER_ASSIGNED;
                })
        );
    }

    // ==========================================
    // 2. JOURNEY STATUS UPDATE
    // ==========================================

    @Test
    void shouldNotifyPatientAfterJourneyStatusUpdate() {

        JourneyStatusChangedEvent event =
                createEvent(
                        PickupJourneyStatus.RIDER_ON_THE_WAY,
                        "Your rider is on the way"
                );

        transactionTemplate.executeWithoutResult(status -> {
            eventPublisher.publishEvent(event);
        });

        verify(
                messagingTemplate,
                times(1)
        ).convertAndSendToUser(
                eq(PATIENT_EMAIL),
                eq(JOURNEY_DESTINATION),
                argThat(payload -> {

                    if (!(payload instanceof JourneyNotificationDto dto)) {
                        return false;
                    }

                    return dto.getJourneyStatus()
                            == PickupJourneyStatus.RIDER_ON_THE_WAY;
                })
        );
    }

    // ==========================================
    // 3. JOURNEY COMPLETED NOTIFICATION
    // ==========================================

    @Test
    void shouldNotifyPatientAfterJourneyCompletedCommit() {

        JourneyStatusChangedEvent event =
                createEvent(
                        PickupJourneyStatus.JOURNEY_COMPLETED,
                        "Your journey has been completed successfully"
                );

        transactionTemplate.executeWithoutResult(status -> {
            eventPublisher.publishEvent(event);
        });

        verify(
                messagingTemplate,
                times(1)
        ).convertAndSendToUser(
                eq(PATIENT_EMAIL),
                eq(JOURNEY_DESTINATION),
                argThat(payload -> {

                    if (!(payload instanceof JourneyNotificationDto dto)) {
                        return false;
                    }

                    return dto.getJourneyStatus()
                            == PickupJourneyStatus.JOURNEY_COMPLETED;
                })
        );
    }

    // ==========================================
    // 4. NO NOTIFICATION ON ROLLBACK
    // ==========================================

    @Test
    void shouldNotNotifyPatientWhenTransactionRollsBack() {

        JourneyStatusChangedEvent event =
                createEvent(
                        PickupJourneyStatus.RIDER_ON_THE_WAY,
                        "Your rider is on the way"
                );

        assertThrows(
                IllegalStateException.class,
                () -> transactionTemplate.executeWithoutResult(status -> {

                    eventPublisher.publishEvent(event);

                    throw new IllegalStateException(
                            "Simulated transaction failure"
                    );
                })
        );

        verifyNoInteractions(messagingTemplate);
    }

    // ==========================================
    // 5. NOTIFICATION SENT TO CORRECT PATIENT
    // ==========================================

    @Test
    void shouldSendNotificationOnlyToTargetPatient() {

        String anotherPatientEmail =
                "another.patient@test.com";

        JourneyStatusChangedEvent event =
                new JourneyStatusChangedEvent(
                        102L,
                        202L,
                        anotherPatientEmail,
                        PickupJourneyStatus.RIDER_ARRIVED,
                        LocalDateTime.now(),
                        "Your rider has arrived"
                );

        transactionTemplate.executeWithoutResult(status -> {
            eventPublisher.publishEvent(event);
        });

        verify(
                messagingTemplate,
                times(1)
        ).convertAndSendToUser(
                eq(anotherPatientEmail),
                eq(JOURNEY_DESTINATION),
                any(JourneyNotificationDto.class)
        );

        verify(
                messagingTemplate,
                never()
        ).convertAndSendToUser(
                eq(PATIENT_EMAIL),
                anyString(),
                any(Object.class)
        );
    }

    // ==========================================
    // 6. NOTIFICATION FAILURE DOES NOT
    //    ROLLBACK COMMITTED TRANSACTION
    // ==========================================

    @Test
    void shouldNotRollbackCommittedTransactionWhenNotificationFails() {

        doThrow(
                new RuntimeException(
                        "Simulated WebSocket failure"
                )
        ).when(messagingTemplate)
                .convertAndSendToUser(
                        eq(PATIENT_EMAIL),
                        eq(JOURNEY_DESTINATION),
                        any(JourneyNotificationDto.class)
                );

        AtomicInteger transactionExecuted =
                new AtomicInteger(0);

        JourneyStatusChangedEvent event =
                createEvent(
                        PickupJourneyStatus.JOURNEY_COMPLETED,
                        "Journey completed"
                );

        assertDoesNotThrow(() -> {

            transactionTemplate.executeWithoutResult(status -> {

                transactionExecuted.incrementAndGet();

                eventPublisher.publishEvent(event);
            });
        });

        assertEquals(
                1,
                transactionExecuted.get()
        );

        verify(
                messagingTemplate,
                times(1)
        ).convertAndSendToUser(
                eq(PATIENT_EMAIL),
                eq(JOURNEY_DESTINATION),
                any(JourneyNotificationDto.class)
        );
    }

    // ==========================================
    // 7. MULTIPLE JOURNEY EVENTS
    // ==========================================

    @Test
    void shouldDeliverMultipleJourneyNotificationsAfterCommit() {

        JourneyStatusChangedEvent firstEvent =
                createEvent(
                        PickupJourneyStatus.RIDER_ASSIGNED,
                        "Rider assigned"
                );

        JourneyStatusChangedEvent secondEvent =
                createEvent(
                        PickupJourneyStatus.RIDER_ON_THE_WAY,
                        "Rider on the way"
                );

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishEvent(firstEvent);

            eventPublisher.publishEvent(secondEvent);

            verifyNoInteractions(messagingTemplate);
        });

        verify(
                messagingTemplate,
                times(2)
        ).convertAndSendToUser(
                eq(PATIENT_EMAIL),
                eq(JOURNEY_DESTINATION),
                any(JourneyNotificationDto.class)
        );
    }

    // ==========================================
    // HELPER METHOD
    // ==========================================

    private JourneyStatusChangedEvent createEvent(
            PickupJourneyStatus journeyStatus,
            String message) {

        return new JourneyStatusChangedEvent(
                PICKUP_ID,
                PATIENT_ID,
                PATIENT_EMAIL,
                journeyStatus,
                LocalDateTime.now(),
                message
        );
    }
}