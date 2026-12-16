package com.homso.service.impl;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.homso.dto.JourneyNotificationDto;

import com.homso.entity.User;

import com.homso.event.JourneyStatusChangedEvent;

import com.homso.repository.UserRepository;

import com.homso.service.JourneyNotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class JourneyNotificationServiceImpl
        implements JourneyNotificationService {

    private static final String JOURNEY_QUEUE =
            "/queue/journey";

    private final SimpMessagingTemplate messagingTemplate;

    private final UserRepository userRepository;

    // ==========================================
    // 1. EXISTING METHOD - NOTIFY PATIENT
    // ==========================================

    @Override
    public void notifyPatient(
            Long patientId,
            JourneyNotificationDto notification) {

        if (patientId == null) {

            throw new IllegalArgumentException(
                    "Patient ID is required"
            );
        }

        if (notification == null) {

            throw new IllegalArgumentException(
                    "Journey notification is required"
            );
        }

        // Resolve patient from database
        User patient = userRepository
                .findById(patientId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Patient not found"
                        )
                );

        if (!Boolean.TRUE.equals(patient.getActive())) {

            log.warn(
                    "Notification skipped for inactive patient {}",
                    patientId
            );

            return;
        }

        // Send notification using authenticated email
        sendToPatient(
                patient.getEmail(),
                notification
        );
    }

    // ==========================================
    // 2. PHASE 6.5.5 - EVENT NOTIFICATION
    // ==========================================

    @Override
    public void sendJourneyNotification(
            JourneyStatusChangedEvent event) {

        if (event == null) {

            throw new IllegalArgumentException(
                    "Journey event is required"
            );
        }

        if (event.patientEmail() == null
                || event.patientEmail().isBlank()) {

            throw new IllegalArgumentException(
                    "Patient email is required"
            );
        }

        // ==========================================
        // BUILD NOTIFICATION DTO
        // ==========================================

        JourneyNotificationDto notification =
                JourneyNotificationDto.builder()

                        .pickupRequestId(
                                event.pickupRequestId()
                        )

                        .journeyStatus(
                                event.journeyStatus()
                        )

                        .updatedAt(
                                event.updatedAt()
                        )

                        .message(
                                buildMessage(
                                        event.journeyStatus(),
                                        event.remarks()
                                )
                        )

                        .build();

        // ==========================================
        // SEND PRIVATE WEBSOCKET MESSAGE
        // ==========================================

        sendToPatient(
                event.patientEmail(),
                notification
        );
    }

    // ==========================================
    // 3. PRIVATE WEBSOCKET DELIVERY
    // ==========================================

    private void sendToPatient(
            String patientEmail,
            JourneyNotificationDto notification) {

        if (patientEmail == null
                || patientEmail.isBlank()) {

            throw new IllegalArgumentException(
                    "Patient email is required"
            );
        }

        messagingTemplate.convertAndSendToUser(
                patientEmail,
                JOURNEY_QUEUE,
                notification
        );

        log.info(
                "Journey notification sent: patient={}, pickupId={}, status={}",
                patientEmail,
                notification.getPickupRequestId(),
                notification.getJourneyStatus()
        );
    }

    // ==========================================
    // 4. BUILD NOTIFICATION MESSAGE
    // ==========================================

    private String buildMessage(
            com.homso.enums.PickupJourneyStatus status,
            String remarks) {

        if (remarks != null && !remarks.isBlank()) {
            return remarks;
        }

        if (status == null) {
            return "Journey status updated";
        }

        return switch (status) {

            case RIDER_ASSIGNED ->
                    "A rider has been assigned to your pickup";

            case RIDER_ON_THE_WAY ->
                    "Your rider is on the way";

            case RIDER_ARRIVED ->
                    "Your rider has arrived";

            case PATIENT_PICKED_UP ->
                    "You have been picked up";

            case REACHED_HOSPITAL ->
                    "You have reached the hospital";

            case CONSULTATION_IN_PROGRESS ->
                    "Your consultation is in progress";

            case CONSULTATION_COMPLETED ->
                    "Your consultation has been completed";

            case RETURN_JOURNEY_STARTED ->
                    "Your return journey has started";

            case PATIENT_DROPPED_HOME ->
                    "You have been dropped home";

            case JOURNEY_COMPLETED ->
                    "Your journey has been completed";
        };
    }
}