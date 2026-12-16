package com.homso.service.impl;

import com.homso.dto.AdminPickupResponseDto;

import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;

import com.homso.enums.PickupRequestStatus;

import com.homso.repository.PickupRequestRepository;

import com.homso.service.AdminPickupService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminPickupServiceImpl
        implements AdminPickupService {

    private final PickupRequestRepository pickupRequestRepository;

    // ==========================================
    // 1. GET ALL PICKUPS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPickupResponseDto> getAllPickups(
            Pageable pageable) {

        return pickupRequestRepository
                .findAll(pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 2. GET PICKUP BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminPickupResponseDto getPickupById(
            Long pickupId) {

        PickupRequest pickup = pickupRequestRepository
                .findById(pickupId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found with ID: "
                                        + pickupId));

        return mapToResponse(pickup);
    }

    // ==========================================
    // 3. SEARCH PICKUPS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPickupResponseDto> searchPickups(
            String keyword,
            Pageable pageable) {

        if (keyword == null || keyword.isBlank()) {
            return getAllPickups(pageable);
        }

        return pickupRequestRepository
                .searchPickups(keyword.trim(), pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 4. FILTER BY STATUS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPickupResponseDto> getPickupsByStatus(
            PickupRequestStatus status,
            Pageable pageable) {

        return pickupRequestRepository
                .findByStatus(status, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 5. FILTER BY RIDER
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPickupResponseDto> getPickupsByRider(
            Long riderId,
            Pageable pageable) {

        return pickupRequestRepository
                .findByRiderRiderId(riderId, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 6. FILTER BY PATIENT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPickupResponseDto> getPickupsByPatient(
            Long patientId,
            Pageable pageable) {

        return pickupRequestRepository
                .findByPatientUserId(patientId, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 7. ENTITY TO DTO
    // ==========================================

    private AdminPickupResponseDto mapToResponse(
            PickupRequest pickup) {

        AdminPickupResponseDto.AdminPickupResponseDtoBuilder builder =
                AdminPickupResponseDto.builder()

                        .pickupRequestId(
                                pickup.getPickupRequestId())

                        .appointmentId(
                                pickup.getAppointment()
                                        .getAppointmentId())

                        .appointmentDate(
                                pickup.getAppointment()
                                        .getAppointmentDate())

                        .appointmentTime(
                                pickup.getAppointment()
                                        .getAppointmentTime())

                        .patientId(
                                pickup.getPatient()
                                        .getUserId())

                        .patientName(
                                pickup.getPatient()
                                        .getName())

                        .patientEmail(
                                pickup.getPatient()
                                        .getEmail())

                        .patientMobileNumber(
                                pickup.getPatient()
                                        .getMobileNumber())

                        .pickupAddress(
                                pickup.getPickupAddress())

                        .pickupLatitude(
                                pickup.getPickupLatitude())

                        .pickupLongitude(
                                pickup.getPickupLongitude())

                        .status(
                                pickup.getStatus())

                        .acceptedAt(
                                pickup.getAcceptedAt())

                        .completedAt(
                                pickup.getCompletedAt())

                        .createdAt(
                                pickup.getCreatedAt())

                        .updatedAt(
                                pickup.getUpdatedAt());

        // Rider is null until pickup is accepted.
        Rider rider = pickup.getRider();

        if (rider != null) {

            builder
                    .riderId(
                            rider.getRiderId())

                    .riderName(
                            rider.getUser().getName())

                    .riderMobileNumber(
                            rider.getUser().getMobileNumber())

                    .vehicleNumber(
                            rider.getVehicleNumber())

                    .vehicleType(
                            rider.getVehicleType());
        }

        return builder.build();
    }
}