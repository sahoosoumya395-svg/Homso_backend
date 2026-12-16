package com.homso.service.impl;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import com.homso.service.PaymentService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.PickupResponseDto;
import com.homso.dto.RiderDashboardDto;

import com.homso.entity.PickupJourneyHistory;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;

import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderStatus;

import com.homso.event.JourneyStatusChangedEvent;

import com.homso.repository.PickupJourneyHistoryRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;

import com.homso.service.RiderPickupService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiderPickupServiceImpl implements RiderPickupService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final PickupRequestRepository pickupRequestRepository;

    private final RiderRepository riderRepository;
    private final PaymentService paymentService;

    // Phase 6.4 - Journey History
    private final PickupJourneyHistoryRepository journeyHistoryRepository;

    // Phase 6.5 - Real-Time Notifications
    private final ApplicationEventPublisher eventPublisher;

    // ==========================================
    // 1. COMPLETE PICKUP
    // ==========================================

    @Override
    @Transactional
    public PickupResponseDto completePickup(
            Long pickupRequestId,
            Long riderId) {

        // Step 1: Lock pickup request
        PickupRequest pickup = pickupRequestRepository
                .lockByPickupRequestId(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        // Step 2: Verify assigned rider
        if (pickup.getRider() == null
                || !pickup.getRider().getRiderId()
                        .equals(riderId)) {

            throw new AccessDeniedException(
                    "You are not assigned to this pickup"
            );
        }

        // Step 3: Only accepted pickups can be completed
        if (pickup.getStatus() != PickupRequestStatus.ACCEPTED) {

            throw new IllegalStateException(
                    "Only accepted pickups can be completed"
            );
        }

        // ==========================================
        // PHASE 6.4 - JOURNEY VALIDATION
        // ==========================================

        // Step 4: Patient must reach home before completion
        if (pickup.getJourneyStatus()
                != PickupJourneyStatus.PATIENT_DROPPED_HOME) {

            throw new IllegalStateException(
                    "Patient must be dropped home before completing pickup"
            );
        }

        // Step 5: Lock rider
        Rider rider = riderRepository
                .lockByRiderId(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"
                        )
                );

        LocalDateTime now = LocalDateTime.now();

        // ==========================================
        // COMPLETE PICKUP
        // ==========================================

        // Step 6: Mark pickup completed
        pickup.setStatus(PickupRequestStatus.COMPLETED);
        pickup.setCompletedAt(now);

        // ==========================================
        // PHASE 6.4 - COMPLETE JOURNEY
        // ==========================================

        // Step 7: Mark journey completed
        pickup.setJourneyStatus(
                PickupJourneyStatus.JOURNEY_COMPLETED
        );

        pickup.setJourneyUpdatedAt(now);

        // ==========================================
        // RESTORE RIDER AVAILABILITY
        // ==========================================

        // Step 8: Rider becomes ONLINE only if active
        if (Boolean.TRUE.equals(rider.getActive())
                && rider.getUser() != null
                && Boolean.TRUE.equals(
                        rider.getUser().getActive())) {

            rider.setStatus(RiderStatus.ONLINE);

        } else {

            rider.setStatus(RiderStatus.OFFLINE);
        }

        // ==========================================
        // SAVE DATABASE CHANGES
        // ==========================================

        // Step 9: Save rider
        riderRepository.save(rider);

        // Step 10: Save pickup
        PickupRequest saved = pickupRequestRepository
                .saveAndFlush(pickup);

        // ==========================================
        // PHASE 6.4 - SAVE JOURNEY HISTORY
        // ==========================================

        PickupJourneyHistory journeyHistory =
                PickupJourneyHistory.builder()
                        .pickupRequest(saved)
                        .journeyStatus(
                                PickupJourneyStatus.JOURNEY_COMPLETED
                        )
                        .updatedAt(now)
                        .remarks(
                                "Patient safely dropped home. Journey completed."
                        )
                        .build();

        journeyHistoryRepository.saveAndFlush(journeyHistory);

        // ==========================================
        // PHASE 6.5 - PUBLISH COMPLETION EVENT
        // ==========================================

        JourneyStatusChangedEvent event =
                new JourneyStatusChangedEvent(
                        saved.getPickupRequestId(),
                        saved.getPatient().getUserId(),
                        saved.getPatient().getEmail(),
                        PickupJourneyStatus.JOURNEY_COMPLETED,
                        now,
                        "Your journey has been completed successfully"
                );

        eventPublisher.publishEvent(event);

        log.info(
                "Journey completion notification event published: "
                        + "pickupId={}, patientId={}, riderId={}",
                saved.getPickupRequestId(),
                saved.getPatient().getUserId(),
                riderId
        );

        // ==========================================
        // PHASE 7 - AUTOMATIC BILL GENERATION
        // ==========================================

        paymentService.generateBill(
                saved.getPickupRequestId()
        );

        log.info(
                "Final payment bill generated for pickupId={}",
                saved.getPickupRequestId()
        );

        return mapToResponse(saved);
        // ==========================================
        // RETURN RESPONSE
        // ==========================================
    }

    // ==========================================
    // 2. GET RIDER PICKUP HISTORY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<PickupResponseDto> getPickupHistory(
            Long riderId) {

        return pickupRequestRepository
                .findByRiderRiderId(riderId)
                .stream()
                .sorted(
                        Comparator.comparing(
                                PickupRequest::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        )
                )
                .map(this::mapToResponse)
                .toList();
    }

    // ==========================================
    // 3. GET RIDER DASHBOARD
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public RiderDashboardDto getRiderDashboard(
            Long riderId) {

        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"
                        )
                );

        long totalPickups = pickupRequestRepository
                .countByRiderRiderId(riderId);

        long activePickups = pickupRequestRepository
                .countByRiderRiderIdAndStatus(
                        riderId,
                        PickupRequestStatus.ACCEPTED
                );

        long completedPickups = pickupRequestRepository
                .countByRiderRiderIdAndStatus(
                        riderId,
                        PickupRequestStatus.COMPLETED
                );

        return RiderDashboardDto.builder()
                .riderId(rider.getRiderId())
                .riderName(rider.getUser().getName())
                .areaName(
                        rider.getArea() != null
                                ? rider.getArea().getAreaName()
                                : null
                )
                .vehicleType(rider.getVehicleType())
                .status(rider.getStatus())
                .totalPickups(totalPickups)
                .activePickups(activePickups)
                .completedPickups(completedPickups)
                .build();
    }

    // ==========================================
    // 4. GET PICKUP DETAILS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PickupResponseDto getPickupDetails(
            Long pickupRequestId,
            Long riderId) {

        PickupRequest pickup = pickupRequestRepository
                .findById(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );

        // Verify rider ownership
        if (pickup.getRider() == null
                || !pickup.getRider().getRiderId()
                        .equals(riderId)) {

            throw new AccessDeniedException(
                    "You are not assigned to this pickup"
            );
        }

        return mapToResponse(pickup);
    }

    // ==========================================
    // 5. MAP ENTITY TO RESPONSE DTO
    // ==========================================

    private PickupResponseDto mapToResponse(
            PickupRequest pickup) {

        Rider rider = pickup.getRider();

        return PickupResponseDto.builder()
                .pickupRequestId(
                        pickup.getPickupRequestId()
                )
                .appointmentId(
                        pickup.getAppointment()
                                .getAppointmentId()
                )
                .patientId(
                        pickup.getPatient().getUserId()
                )
                .patientName(
                        pickup.getPatient().getName()
                )
                .riderId(
                        rider != null
                                ? rider.getRiderId()
                                : null
                )
                .riderName(
                        rider != null
                                ? rider.getUser().getName()
                                : null
                )
                .riderVehicleType(
                        rider != null
                                ? rider.getVehicleType()
                                : null
                )
                .riderVehicleNumber(
                        rider != null
                                ? rider.getVehicleNumber()
                                : null
                )
                .pickupAddress(
                        pickup.getPickupAddress()
                )
                .pickupLatitude(
                        pickup.getPickupLatitude()
                )
                .pickupLongitude(
                        pickup.getPickupLongitude()
                )
                .status(pickup.getStatus())
                .acceptedAt(pickup.getAcceptedAt())
                .completedAt(pickup.getCompletedAt())
                .createdAt(pickup.getCreatedAt())
                .build();
    }
}