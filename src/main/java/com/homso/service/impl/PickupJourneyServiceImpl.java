package com.homso.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.JourneyHistoryResponseDto;
import com.homso.dto.JourneyUpdateRequestDto;
import com.homso.dto.PickupJourneyResponseDto;

import com.homso.entity.PickupJourneyHistory;
import com.homso.entity.PickupRequest;

import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;

import com.homso.event.JourneyStatusChangedEvent;

import com.homso.repository.PickupJourneyHistoryRepository;
import com.homso.repository.PickupRequestRepository;

import com.homso.service.PickupJourneyService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PickupJourneyServiceImpl
        implements PickupJourneyService {

    private final PickupRequestRepository pickupRepository;

    private final PickupJourneyHistoryRepository historyRepository;

    // Phase 6.5.5 - Publish journey events
    private final ApplicationEventPublisher eventPublisher;

    // ==========================================
    // 1. UPDATE JOURNEY
    // ==========================================

    @Override
    @Transactional
    public PickupJourneyResponseDto updateJourney(
            Long pickupRequestId,
            Long riderId,
            JourneyUpdateRequestDto request) {

        PickupRequest pickup = pickupRepository
                .lockByPickupRequestId(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        // Verify assigned rider
        validateRider(pickup, riderId);

        // Pickup must be accepted
        if (pickup.getStatus()
                != PickupRequestStatus.ACCEPTED) {

            throw new IllegalStateException(
                    "Only accepted pickups can update journey"
            );
        }

        PickupJourneyStatus current =
                pickup.getJourneyStatus();

        PickupJourneyStatus next =
                request.getJourneyStatus();

        if (next == null) {

            throw new IllegalArgumentException(
                    "Journey status is required"
            );
        }

        // System-only statuses cannot be set by rider
        if (next == PickupJourneyStatus.RIDER_ASSIGNED
                || next == PickupJourneyStatus.JOURNEY_COMPLETED) {

            throw new IllegalStateException(
                    "This journey status is managed by the system"
            );
        }

        // Validate sequential journey transition
        validateTransition(current, next);

        LocalDateTime now = LocalDateTime.now();

        // ==========================================
        // UPDATE JOURNEY
        // ==========================================

        pickup.setJourneyStatus(next);
        pickup.setJourneyUpdatedAt(now);

        pickupRepository.save(pickup);

        // ==========================================
        // SAVE JOURNEY HISTORY
        // ==========================================

        saveHistory(
                pickup,
                next,
                request.getRemarks(),
                now
        );

        // ==========================================
        // PHASE 6.5.5 - PUBLISH EVENT
        // ==========================================

        publishJourneyEvent(
                pickup,
                next,
                request.getRemarks(),
                now
        );

        return mapToResponse(pickup);
    }

    // ==========================================
    // 2. GET JOURNEY FOR RIDER
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PickupJourneyResponseDto getJourneyForRider(
            Long pickupRequestId,
            Long riderId) {

        PickupRequest pickup = pickupRepository
                .findById(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        validateRider(pickup, riderId);

        return mapToResponse(pickup);
    }

    // ==========================================
    // 3. GET JOURNEY FOR PATIENT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PickupJourneyResponseDto getJourneyForPatient(
            Long pickupRequestId,
            Long patientId) {

        PickupRequest pickup = pickupRepository
                .findById(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        if (!pickup.getPatient()
                .getUserId().equals(patientId)) {

            throw new AccessDeniedException(
                    "You cannot view another patient's journey"
            );
        }

        return mapToResponse(pickup);
    }

    // ==========================================
    // 4. INITIALIZE JOURNEY
    // ==========================================

    @Override
    @Transactional
    public void initializeJourney(Long pickupRequestId) {

        PickupRequest pickup = pickupRepository
                .lockByPickupRequestId(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        if (pickup.getStatus()
                != PickupRequestStatus.ACCEPTED
                || pickup.getRider() == null) {

            throw new IllegalStateException(
                    "Journey can start only after rider assignment"
            );
        }

        // Idempotent initialization
        if (pickup.getJourneyStatus() != null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        pickup.setJourneyStatus(
                PickupJourneyStatus.RIDER_ASSIGNED
        );

        pickup.setJourneyUpdatedAt(now);

        pickupRepository.save(pickup);

        saveHistory(
                pickup,
                PickupJourneyStatus.RIDER_ASSIGNED,
                "Rider assigned",
                now
        );

        // Phase 6.5.5 - Publish event
        publishJourneyEvent(
                pickup,
                PickupJourneyStatus.RIDER_ASSIGNED,
                "Rider assigned",
                now
        );
    }

    // ==========================================
    // 5. COMPLETE JOURNEY
    // ==========================================

    @Override
    @Transactional
    public void completeJourney(Long pickupRequestId) {

        PickupRequest pickup = pickupRepository
                .lockByPickupRequestId(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        if (pickup.getStatus()
                != PickupRequestStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Pickup must be completed first"
            );
        }

        if (pickup.getJourneyStatus()
                == PickupJourneyStatus.JOURNEY_COMPLETED) {
            return;
        }

        if (pickup.getJourneyStatus()
                != PickupJourneyStatus.PATIENT_DROPPED_HOME) {

            throw new IllegalStateException(
                    "Patient must be dropped home before completion"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        pickup.setJourneyStatus(
                PickupJourneyStatus.JOURNEY_COMPLETED
        );

        pickup.setJourneyUpdatedAt(now);

        pickupRepository.save(pickup);

        saveHistory(
                pickup,
                PickupJourneyStatus.JOURNEY_COMPLETED,
                "Journey completed",
                now
        );

        // Phase 6.5.5 - Publish event
        publishJourneyEvent(
                pickup,
                PickupJourneyStatus.JOURNEY_COMPLETED,
                "Journey completed",
                now
        );
    }

    // ==========================================
    // 6. VALIDATE RIDER
    // ==========================================

    private void validateRider(
            PickupRequest pickup,
            Long riderId) {

        if (pickup.getRider() == null
                || !pickup.getRider()
                        .getRiderId()
                        .equals(riderId)) {

            throw new AccessDeniedException(
                    "You are not assigned to this pickup"
            );
        }
    }

    // ==========================================
    // 7. VALIDATE JOURNEY TRANSITION
    // ==========================================

    private void validateTransition(
            PickupJourneyStatus current,
            PickupJourneyStatus next) {

        if (current == null) {

            throw new IllegalStateException(
                    "Journey has not been initialized"
            );
        }

        PickupJourneyStatus expected = switch (current) {

            case RIDER_ASSIGNED ->
                    PickupJourneyStatus.RIDER_ON_THE_WAY;

            case RIDER_ON_THE_WAY ->
                    PickupJourneyStatus.RIDER_ARRIVED;

            case RIDER_ARRIVED ->
                    PickupJourneyStatus.PATIENT_PICKED_UP;

            case PATIENT_PICKED_UP ->
                    PickupJourneyStatus.REACHED_HOSPITAL;

            case REACHED_HOSPITAL ->
                    PickupJourneyStatus.CONSULTATION_IN_PROGRESS;

            case CONSULTATION_IN_PROGRESS ->
                    PickupJourneyStatus.CONSULTATION_COMPLETED;

            case CONSULTATION_COMPLETED ->
                    PickupJourneyStatus.RETURN_JOURNEY_STARTED;

            case RETURN_JOURNEY_STARTED ->
                    PickupJourneyStatus.PATIENT_DROPPED_HOME;

            case PATIENT_DROPPED_HOME,
                 JOURNEY_COMPLETED -> null;
        };

        if (expected == null || expected != next) {

            throw new IllegalStateException(
                    "Invalid journey transition from "
                            + current + " to " + next
            );
        }
    }

    // ==========================================
    // 8. SAVE JOURNEY HISTORY
    // ==========================================

    private void saveHistory(
            PickupRequest pickup,
            PickupJourneyStatus status,
            String remarks,
            LocalDateTime now) {

        PickupJourneyHistory history =
                PickupJourneyHistory.builder()
                        .pickupRequest(pickup)
                        .journeyStatus(status)
                        .remarks(remarks)
                        .updatedAt(now)
                        .build();

        historyRepository.save(history);
    }

    // ==========================================
    // 9. PUBLISH JOURNEY EVENT
    // ==========================================

    private void publishJourneyEvent(
            PickupRequest pickup,
            PickupJourneyStatus status,
            String remarks,
            LocalDateTime now) {

        JourneyStatusChangedEvent event =
                new JourneyStatusChangedEvent(
                        pickup.getPickupRequestId(),
                        pickup.getPatient().getUserId(),
                        pickup.getPatient().getEmail(),
                        status,
                        now,
                        remarks
                );

        eventPublisher.publishEvent(event);
    }

    // ==========================================
    // 10. MAP RESPONSE
    // ==========================================

    private PickupJourneyResponseDto mapToResponse(
            PickupRequest pickup) {

        List<JourneyHistoryResponseDto> history =
                historyRepository
                        .findByPickupRequestPickupRequestIdOrderByUpdatedAtAscHistoryIdAsc(
                                pickup.getPickupRequestId()
                        )
                        .stream()
                        .map(item ->
                                JourneyHistoryResponseDto.builder()
                                        .historyId(
                                                item.getHistoryId()
                                        )
                                        .journeyStatus(
                                                item.getJourneyStatus()
                                        )
                                        .updatedAt(
                                                item.getUpdatedAt()
                                        )
                                        .remarks(
                                                item.getRemarks()
                                        )
                                        .build()
                        )
                        .toList();

        return PickupJourneyResponseDto.builder()
                .pickupRequestId(
                        pickup.getPickupRequestId()
                )
                .patientId(
                        pickup.getPatient().getUserId()
                )
                .patientName(
                        pickup.getPatient().getName()
                )
                .riderId(
                        pickup.getRider() != null
                                ? pickup.getRider().getRiderId()
                                : null
                )
                .riderName(
                        pickup.getRider() != null
                                ? pickup.getRider().getUser().getName()
                                : null
                )
                .pickupStatus(pickup.getStatus())
                .journeyStatus(pickup.getJourneyStatus())
                .journeyUpdatedAt(
                        pickup.getJourneyUpdatedAt()
                )
                .history(history)
                .build();
    }
}