package com.homso.service.impl;

import com.homso.dto.PickupRequestDto;
import com.homso.dto.PickupResponseDto;

import com.homso.entity.Appointment;
import com.homso.entity.PickupRequest;
import com.homso.entity.RiderPickupOffer;
import com.homso.entity.User;

import com.homso.enums.AppointmentStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderOfferStatus;
import com.homso.enums.RoleType;

import com.homso.event.PickupRequestCreatedEvent;

import com.homso.repository.AppointmentRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderPickupOfferRepository;
import com.homso.repository.UserRepository;

import com.homso.service.PickupRequestService;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Comparator;

@Service
@RequiredArgsConstructor
public class PickupRequestServiceImpl
        implements PickupRequestService {

    private final PickupRequestRepository pickupRequestRepository;

    private final AppointmentRepository appointmentRepository;

    private final UserRepository userRepository;

    private final RiderPickupOfferRepository offerRepository;

    private final ApplicationEventPublisher eventPublisher;

    // ==========================================
    // 1. CREATE PICKUP REQUEST
    // ==========================================

    @Override
    @Transactional
    public PickupResponseDto createPickupRequest(
            Long patientId,
            PickupRequestDto request) {

        User patient = userRepository.findById(patientId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Patient not found"));

        if (patient.getRole() != RoleType.PATIENT) {

            throw new IllegalArgumentException(
                    "Only patients can request pickup");
        }

        if (!Boolean.TRUE.equals(patient.getActive())) {

            throw new IllegalArgumentException(
                    "Patient account is inactive");
        }

        Appointment appointment = appointmentRepository
                .findById(request.getAppointmentId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Appointment not found"));

        // Verify appointment ownership
        if (!appointment.getPatient().getUserId()
                .equals(patientId)) {

            throw new AccessDeniedException(
                    "This appointment does not belong to you");
        }

        // Verify appointment status
        if (appointment.getStatus()
                != AppointmentStatus.BOOKED) {

            throw new IllegalArgumentException(
                    "Pickup requires a BOOKED appointment");
        }

        LocalDateTime appointmentDateTime =
                LocalDateTime.of(
                        appointment.getAppointmentDate(),
                        appointment.getAppointmentTime());

        // Prevent pickup for past appointments
        if (!appointmentDateTime.isAfter(
                LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Cannot request pickup for a past appointment");
        }

        // Prevent duplicate pickup requests
        if (pickupRequestRepository
                .existsByAppointmentAppointmentId(
                        appointment.getAppointmentId())) {

            throw new IllegalArgumentException(
                    "Pickup request already exists for this appointment");
        }

        // Validate pickup coordinates
        if (request.getPickupLatitude() == null
                || request.getPickupLongitude() == null
                || !Double.isFinite(request.getPickupLatitude())
                || !Double.isFinite(request.getPickupLongitude())
                || request.getPickupLatitude() < -90
                || request.getPickupLatitude() > 90
                || request.getPickupLongitude() < -180
                || request.getPickupLongitude() > 180) {

            throw new IllegalArgumentException(
                    "Invalid pickup coordinates");
        }

        // Validate pickup address
        if (request.getPickupAddress() == null
                || request.getPickupAddress().isBlank()) {

            throw new IllegalArgumentException(
                    "Pickup address is required");
        }

        if (request.getPickupAddress().trim().length() > 500) {

            throw new IllegalArgumentException(
                    "Pickup address cannot exceed 500 characters");
        }

        PickupRequest pickupRequest =
                PickupRequest.builder()
                        .appointment(appointment)
                        .patient(patient)
                        .pickupLatitude(
                                request.getPickupLatitude())
                        .pickupLongitude(
                                request.getPickupLongitude())
                        .pickupAddress(
                                request.getPickupAddress().trim())
                        .status(PickupRequestStatus.PENDING)
                        .build();

        PickupRequest saved =
                pickupRequestRepository
                        .saveAndFlush(pickupRequest);

        // Trigger rider dispatch after successful commit
        eventPublisher.publishEvent(
                new PickupRequestCreatedEvent(
                        saved.getPickupRequestId())
        );

        return mapToResponse(saved);
    }

    // ==========================================
    // 2. GET PICKUP REQUEST BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PickupResponseDto getPickupRequestById(
            Long pickupRequestId,
            Long patientId) {

        PickupRequest pickup =
                findOwnedPickup(
                        pickupRequestId,
                        patientId);

        return mapToResponse(pickup);
    }

    // ==========================================
    // 3. GET MY PICKUP REQUESTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<PickupResponseDto> getMyPickupRequests(
            Long patientId) {

        return pickupRequestRepository
                .findByPatientUserId(patientId)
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
    // 4. CANCEL PICKUP REQUEST
    // ==========================================

    @Override
    @Transactional
    public PickupResponseDto cancelPickupRequest(
            Long pickupRequestId,
            Long patientId) {

        // Lock pickup request before cancellation
        PickupRequest pickup =
                pickupRequestRepository
                        .lockByPickupRequestId(pickupRequestId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Pickup request not found"));

        // Verify patient ownership
        if (!pickup.getPatient().getUserId()
                .equals(patientId)) {

            throw new AccessDeniedException(
                    "You cannot cancel another patient's pickup");
        }

        // Only pending requests can be cancelled
        if (pickup.getStatus()
                != PickupRequestStatus.PENDING) {

            throw new IllegalArgumentException(
                    "Only pending pickup requests can be cancelled");
        }

        LocalDateTime now = LocalDateTime.now();

        pickup.setStatus(PickupRequestStatus.CANCELLED);

        // Find all pending offers for this pickup
        List<RiderPickupOffer> pendingOffers =
                offerRepository.findByPickupRequestAndStatus(
                        pickup,
                        RiderOfferStatus.PENDING
                );

        // Cancel pending rider offers
        for (RiderPickupOffer offer : pendingOffers) {

            offer.setStatus(RiderOfferStatus.CANCELLED);

            offer.setRespondedAt(now);
        }

        offerRepository.saveAll(pendingOffers);

        PickupRequest saved =
                pickupRequestRepository.saveAndFlush(pickup);

        return mapToResponse(saved);
    }

    // ==========================================
    // 5. CHECK PICKUP OWNERSHIP
    // ==========================================

    private PickupRequest findOwnedPickup(
            Long pickupRequestId,
            Long patientId) {

        PickupRequest pickup =
                pickupRequestRepository
                        .findById(pickupRequestId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Pickup request not found"));

        if (!pickup.getPatient().getUserId()
                .equals(patientId)) {

            throw new AccessDeniedException(
                    "You cannot access another patient's pickup");
        }

        return pickup;
    }

    // ==========================================
    // 6. ENTITY TO DTO
    // ==========================================

    private PickupResponseDto mapToResponse(
            PickupRequest pickup) {

        return PickupResponseDto.builder()

                .pickupRequestId(
                        pickup.getPickupRequestId())

                .appointmentId(
                        pickup.getAppointment()
                                .getAppointmentId())

                .patientId(
                        pickup.getPatient().getUserId())

                .patientName(
                        pickup.getPatient().getName())

                .riderId(
                        pickup.getRider() == null
                                ? null
                                : pickup.getRider().getRiderId())

                .riderName(
                        pickup.getRider() == null
                                ? null
                                : pickup.getRider()
                                        .getUser().getName())
                
             // NEW: Rider vehicle type
                .riderVehicleType(
                        pickup.getRider() == null
                                ? null
                                : pickup.getRider().getVehicleType() == null
                                        ? null
                                        : pickup.getRider()
                                                .getVehicleType().toString())

                // NEW: Rider vehicle number
                .riderVehicleNumber(
                        pickup.getRider() == null
                                ? null
                                : pickup.getRider().getVehicleNumber())
                

                .pickupAddress(
                        pickup.getPickupAddress())

                .pickupLatitude(
                        pickup.getPickupLatitude())

                .pickupLongitude(
                        pickup.getPickupLongitude())

                .status(pickup.getStatus())

                .acceptedAt(pickup.getAcceptedAt())

                .completedAt(pickup.getCompletedAt())

                .createdAt(pickup.getCreatedAt())

                .build();
    }
}