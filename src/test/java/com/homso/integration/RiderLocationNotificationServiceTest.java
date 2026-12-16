package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.homso.dto.RiderLocationNotificationDto;
import com.homso.entity.PickupRequest;
import com.homso.entity.User;
import com.homso.enums.PickupRequestStatus;
import com.homso.event.RiderLocationUpdatedEvent;
import com.homso.repository.PickupRequestRepository;
import com.homso.service.impl.RiderLocationNotificationServiceImpl;

@ExtendWith(MockitoExtension.class)
class RiderLocationNotificationServiceTest {

    @Mock
    private PickupRequestRepository pickupRequestRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private RiderLocationNotificationServiceImpl notificationService;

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
    // TEST 1: GPS NOTIFICATION TO ASSIGNED PATIENT
    // ==========================================

    @Test
    void shouldSendLocationToAssignedPatient() {

        User patient = new User();
        patient.setEmail("patient@test.com");

        PickupRequest pickup = new PickupRequest();
        pickup.setPickupRequestId(10L);
        pickup.setPatient(patient);

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(List.of(pickup));

        notificationService.sendLocationNotification(event);

        ArgumentCaptor<RiderLocationNotificationDto> captor =
                ArgumentCaptor.forClass(
                    RiderLocationNotificationDto.class
                );

        verify(messagingTemplate).convertAndSendToUser(
                eq("patient@test.com"),
                eq("/queue/rider-location"),
                captor.capture()
        );

        RiderLocationNotificationDto notification =
                captor.getValue();

        assertEquals(
                10L,
                notification.getPickupRequestId()
        );

        assertEquals(
                5L,
                notification.getRiderId()
        );

        assertEquals(
                20.2961,
                notification.getLatitude()
        );

        assertEquals(
                85.8245,
                notification.getLongitude()
        );

        assertEquals(
                event.updatedAt(),
                notification.getUpdatedAt()
        );
    }

    // ==========================================
    // TEST 2: NO ACCEPTED PICKUP
    // ==========================================

    @Test
    void shouldNotSendLocationWithoutAcceptedPickup() {

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(List.of());

        notificationService.sendLocationNotification(event);

        verifyNoInteractions(messagingTemplate);
    }

    // ==========================================
    // TEST 3: PATIENT EMAIL IS NULL
    // ==========================================

    @Test
    void shouldSkipPatientWithNullEmail() {

        User patient = new User();
        patient.setEmail(null);

        PickupRequest pickup = new PickupRequest();
        pickup.setPickupRequestId(11L);
        pickup.setPatient(patient);

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(List.of(pickup));

        notificationService.sendLocationNotification(event);

        verifyNoInteractions(messagingTemplate);
    }

    // ==========================================
    // TEST 4: PATIENT EMAIL IS BLANK
    // ==========================================

    @Test
    void shouldSkipPatientWithBlankEmail() {

        User patient = new User();
        patient.setEmail("   ");

        PickupRequest pickup = new PickupRequest();
        pickup.setPickupRequestId(12L);
        pickup.setPatient(patient);

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(List.of(pickup));

        notificationService.sendLocationNotification(event);

        verifyNoInteractions(messagingTemplate);
    }

    // ==========================================
    // TEST 5: MULTIPLE ACCEPTED PICKUPS
    // ==========================================

    @Test
    void shouldSendLocationToAllAssignedPatients() {

        User patient1 = new User();
        patient1.setEmail("patient1@test.com");

        User patient2 = new User();
        patient2.setEmail("patient2@test.com");

        PickupRequest pickup1 = new PickupRequest();
        pickup1.setPickupRequestId(13L);
        pickup1.setPatient(patient1);

        PickupRequest pickup2 = new PickupRequest();
        pickup2.setPickupRequestId(14L);
        pickup2.setPatient(patient2);

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(
            List.of(pickup1, pickup2)
        );

        notificationService.sendLocationNotification(event);

        verify(messagingTemplate).convertAndSendToUser(
                eq("patient1@test.com"),
                eq("/queue/rider-location"),
                any(RiderLocationNotificationDto.class)
        );

        verify(messagingTemplate).convertAndSendToUser(
                eq("patient2@test.com"),
                eq("/queue/rider-location"),
                any(RiderLocationNotificationDto.class)
        );

        verify(messagingTemplate, times(2))
                .convertAndSendToUser(
                    anyString(),
                    eq("/queue/rider-location"),
                    any(RiderLocationNotificationDto.class)
                );
    }

    // ==========================================
    // TEST 6: CORRECT RIDER ID
    // ==========================================

    @Test
    void shouldQueryPickupUsingCorrectRiderId() {

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(List.of());

        notificationService.sendLocationNotification(event);

        verify(pickupRequestRepository, times(1))
                .findByRiderRiderIdAndStatus(
                    5L,
                    PickupRequestStatus.ACCEPTED
                );

        verifyNoInteractions(messagingTemplate);
    }

    // ==========================================
    // TEST 7: CORRECT NOTIFICATION DESTINATION
    // ==========================================

    @Test
    void shouldUseCorrectWebSocketDestination() {

        User patient = new User();
        patient.setEmail("patient@test.com");

        PickupRequest pickup = new PickupRequest();
        pickup.setPickupRequestId(15L);
        pickup.setPatient(patient);

        when(
            pickupRequestRepository.findByRiderRiderIdAndStatus(
                5L,
                PickupRequestStatus.ACCEPTED
            )
        ).thenReturn(List.of(pickup));

        notificationService.sendLocationNotification(event);

        verify(messagingTemplate).convertAndSendToUser(
                eq("patient@test.com"),
                eq("/queue/rider-location"),
                any(RiderLocationNotificationDto.class)
        );
    }
}