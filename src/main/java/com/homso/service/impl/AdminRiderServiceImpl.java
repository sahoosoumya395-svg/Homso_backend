package com.homso.service.impl;

import com.homso.dto.AdminRiderResponseDto;

import com.homso.entity.Rider;

import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderStatus;

import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;

import com.homso.service.AdminRiderService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminRiderServiceImpl
        implements AdminRiderService {

    private final RiderRepository riderRepository;

    private final PickupRequestRepository pickupRequestRepository;

    // ==========================================
    // 1. GET ALL RIDERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminRiderResponseDto> getAllRiders(
            Pageable pageable) {

        return riderRepository
                .findAll(pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 2. GET RIDER BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminRiderResponseDto getRiderById(
            Long riderId) {

        Rider rider = findRider(riderId);

        return mapToResponse(rider);
    }

    // ==========================================
    // 3. SEARCH RIDERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminRiderResponseDto> searchRiders(
            String keyword,
            Pageable pageable) {

        if (keyword == null || keyword.isBlank()) {

            return getAllRiders(pageable);
        }

        return riderRepository
                .searchRiders(keyword.trim(), pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 4. ACTIVATE RIDER
    // ==========================================

    @Override
    @Transactional
    public AdminRiderResponseDto activateRider(
            Long riderId) {

        Rider rider = riderRepository
                .lockByRiderId(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found with ID: "
                                        + riderId));

        rider.setActive(true);

        // Rider must explicitly go online again.
        rider.setStatus(RiderStatus.OFFLINE);

        Rider saved = riderRepository.save(rider);

        return mapToResponse(saved);
    }

    // ==========================================
    // 5. DEACTIVATE RIDER
    // ==========================================

    @Override
    @Transactional
    public AdminRiderResponseDto deactivateRider(
            Long riderId) {

        // Lock rider before changing availability.
        Rider rider = riderRepository
                .lockByRiderId(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found with ID: "
                                        + riderId));

        // Prevent deactivation during active pickup.
        boolean hasActivePickup =
                pickupRequestRepository
                        .existsByRiderRiderIdAndStatus(
                                riderId,
                                PickupRequestStatus.ACCEPTED);

        if (hasActivePickup) {

            throw new IllegalStateException(
                    "Cannot deactivate rider with an active pickup");
        }

        rider.setActive(false);

        rider.setStatus(RiderStatus.OFFLINE);

        Rider saved = riderRepository.save(rider);

        return mapToResponse(saved);
    }

    // ==========================================
    // 6. FIND RIDER
    // ==========================================

    private Rider findRider(Long riderId) {

        return riderRepository
                .findById(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found with ID: "
                                        + riderId));
    }

    // ==========================================
    // 7. ENTITY TO DTO
    // ==========================================

    private AdminRiderResponseDto mapToResponse(
            Rider rider) {

        return AdminRiderResponseDto.builder()

                .riderId(rider.getRiderId())

                .userId(
                        rider.getUser().getUserId())

                .riderName(
                        rider.getUser().getName())

                .email(
                        rider.getUser().getEmail())

                .mobileNumber(
                        rider.getUser().getMobileNumber())

                .areaId(
                        rider.getArea().getAreaId())

                .vehicleNumber(
                        rider.getVehicleNumber())

                .vehicleType(
                        rider.getVehicleType())

                .drivingLicenseNumber(
                        rider.getDrivingLicenseNumber())

                .status(
                        rider.getStatus())

                .active(
                        rider.getActive())

                .userActive(
                        rider.getUser().getActive())

                .currentLatitude(
                        rider.getCurrentLatitude())

                .currentLongitude(
                        rider.getCurrentLongitude())

                .lastLocationUpdatedAt(
                        rider.getLastLocationUpdatedAt())

                .createdAt(
                        rider.getCreatedAt())

                .updatedAt(
                        rider.getUpdatedAt())

                .build();
    }
}