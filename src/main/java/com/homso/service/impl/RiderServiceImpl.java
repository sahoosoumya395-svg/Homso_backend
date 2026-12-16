package com.homso.service.impl;

import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;

import com.homso.event.RiderLocationUpdatedEvent;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.RiderLocationRequestDto;
import com.homso.dto.RiderLocationResponseDto;
import com.homso.dto.RiderRequestDto;
import com.homso.dto.RiderResponseDto;
import com.homso.entity.Area;
import com.homso.entity.Rider;
import com.homso.entity.User;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderStatus;
import com.homso.enums.RoleType;
import com.homso.repository.AreaRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;
import com.homso.service.RiderService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RiderServiceImpl implements RiderService {

    private final RiderRepository riderRepository;
    private final UserRepository userRepository;
    private final AreaRepository areaRepository;
    private final PickupRequestRepository pickupRequestRepository;
    private final ApplicationEventPublisher eventPublisher;

    // ==========================================
    // 1. UPDATE RIDER LOCATION
    // ==========================================
    @Override
    @Transactional
    public RiderLocationResponseDto updateRiderLocation(
            Long userId,
            RiderLocationRequestDto request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Location request is required");
        }

        Double latitude = request.getLatitude();
        Double longitude = request.getLongitude();

        if (latitude == null
                || longitude == null
                || !Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90
                || latitude > 90
                || longitude < -180
                || longitude > 180) {

            throw new IllegalArgumentException(
                    "Invalid GPS coordinates");
        }

        Rider rider = findAndLockRiderByUserId(userId);

        validateRiderAccount(rider);

        rider.setCurrentLatitude(latitude);
        rider.setCurrentLongitude(longitude);
        rider.setLastLocationUpdatedAt(LocalDateTime.now());

        Rider saved = riderRepository.save(rider);

        eventPublisher.publishEvent(
                new RiderLocationUpdatedEvent(
                        saved.getRiderId(),
                        saved.getCurrentLatitude(),
                        saved.getCurrentLongitude(),
                        saved.getLastLocationUpdatedAt()
                )
        );

        return RiderLocationResponseDto.builder()
                .riderId(saved.getRiderId())
                .latitude(saved.getCurrentLatitude())
                .longitude(saved.getCurrentLongitude())
                .lastLocationUpdatedAt(
                        saved.getLastLocationUpdatedAt())
                .message("Rider location updated successfully")
                .build();
    }
    // ==========================================
    // 2. REGISTER RIDER
    // ==========================================

    @Override
    @Transactional
    public RiderResponseDto registerRider(
            Long userId,
            RiderRequestDto request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Rider registration details are required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));

        if (user.getRole() != RoleType.RIDER) {
            throw new IllegalArgumentException(
                    "Only RIDER users can create a rider profile");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException(
                    "User account is inactive");
        }

        if (riderRepository.existsByUserUserId(userId)) {
            throw new IllegalArgumentException(
                    "Rider profile already exists");
        }

        if (request.getAreaId() == null) {
            throw new IllegalArgumentException(
                    "Area ID is required");
        }

        Area area = areaRepository.findById(request.getAreaId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Area not found"));

        if (!Boolean.TRUE.equals(area.getActive())) {
            throw new IllegalArgumentException(
                    "Selected area is inactive");
        }

        String vehicleNumber = normalizeRequired(
                request.getVehicleNumber(),
                "Vehicle number",
                30);

        String licenseNumber = normalizeRequired(
                request.getDrivingLicenseNumber(),
                "Driving license number",
                50);

        String vehicleType = requiredText(
                request.getVehicleType(),
                "Vehicle type",
                50);

        if (riderRepository.existsByVehicleNumber(vehicleNumber)) {
            throw new IllegalArgumentException(
                    "Vehicle number already registered");
        }

        if (riderRepository.existsByDrivingLicenseNumber(
                licenseNumber)) {

            throw new IllegalArgumentException(
                    "Driving license already registered");
        }

        Rider rider = Rider.builder()
                .user(user)
                .area(area)
                .vehicleNumber(vehicleNumber)
                .vehicleType(vehicleType)
                .drivingLicenseNumber(licenseNumber)
                .status(RiderStatus.OFFLINE)
                .active(true)
                .build();

        return mapToResponse(riderRepository.save(rider));
    }

    // ==========================================
    // 3. GET RIDER BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public RiderResponseDto getRiderById(Long riderId) {

        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"));

        return mapToResponse(rider);
    }

    // ==========================================
    // 4. GET RIDER BY USER ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public RiderResponseDto getRiderByUserId(Long userId) {

        Rider rider = riderRepository.findByUserUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider profile not found"));

        return mapToResponse(rider);
    }

    // ==========================================
    // 5. GET ALL RIDERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<RiderResponseDto> getAllRiders() {

        return riderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ==========================================
    // 6. GET ONLINE RIDERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<RiderResponseDto> getOnlineRiders() {

        return riderRepository
                .findByStatusAndActiveTrue(RiderStatus.ONLINE)
                .stream()
                .filter(rider ->
                        Boolean.TRUE.equals(
                                rider.getUser().getActive()))
                .filter(rider ->
                        Boolean.TRUE.equals(
                                rider.getArea().getActive()))
                .map(this::mapToResponse)
                .toList();
    }

    // ==========================================
    // 7. RIDER GO ONLINE / OFFLINE
    // ==========================================

    @Override
    @Transactional
    public RiderResponseDto updateRiderStatus(
            Long userId,
            RiderStatus status) {

        // Riders cannot manually select BUSY.
        if (status != RiderStatus.ONLINE
                && status != RiderStatus.OFFLINE) {

            throw new IllegalArgumentException(
                    "Rider can only select ONLINE or OFFLINE");
        }

        Rider rider = findAndLockRiderByUserId(userId);

        validateRiderAccount(rider);

        // BUSY is controlled by pickup acceptance/completion.
        if (rider.getStatus() == RiderStatus.BUSY) {

            throw new IllegalStateException(
                    "Cannot change availability during an active pickup");
        }

        if (hasActivePickup(rider)) {

            throw new IllegalStateException(
                    "Complete the active pickup before changing availability");
        }

        if (status == RiderStatus.ONLINE
                && !Boolean.TRUE.equals(
                        rider.getArea().getActive())) {

            throw new IllegalStateException(
                    "Cannot go ONLINE in an inactive area");
        }

        rider.setStatus(status);

        return mapToResponse(riderRepository.save(rider));
    }

    // ==========================================
    // 8. ADMIN ACTIVATE / DEACTIVATE RIDER
    // ==========================================

    @Override
    @Transactional
    public RiderResponseDto updateRiderActiveStatus(
            Long riderId,
            Boolean active) {

        if (active == null) {
            throw new IllegalArgumentException(
                    "Active status is required");
        }

        Rider rider = riderRepository.lockByRiderId(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"));

        if (!active) {

            if (rider.getStatus() == RiderStatus.BUSY) {

                throw new IllegalStateException(
                        "Cannot deactivate a BUSY rider");
            }

            if (hasActivePickup(rider)) {

                throw new IllegalStateException(
                        "Cannot deactivate rider during an active pickup");
            }
        }

        rider.setActive(active);

        // Activation does not automatically make a rider ONLINE.
        if (!active) {
            rider.setStatus(RiderStatus.OFFLINE);
        }

        return mapToResponse(riderRepository.save(rider));
    }

    // ==========================================
    // 9. FIND AND LOCK RIDER
    // ==========================================

    private Rider findAndLockRiderByUserId(Long userId) {

        Rider rider = riderRepository.findByUserUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider profile not found"));

        return riderRepository.lockByRiderId(rider.getRiderId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"));
    }

    // ==========================================
    // 10. VALIDATE RIDER ACCOUNT
    // ==========================================

    private void validateRiderAccount(Rider rider) {

        if (!Boolean.TRUE.equals(rider.getActive())
                || !Boolean.TRUE.equals(
                        rider.getUser().getActive())) {

            throw new IllegalStateException(
                    "Rider account is inactive");
        }

        if (rider.getUser().getRole() != RoleType.RIDER) {

            throw new IllegalArgumentException(
                    "Only RIDER users can perform this action");
        }
    }

    // ==========================================
    // 11. CHECK ACTIVE PICKUP
    // ==========================================

    private boolean hasActivePickup(Rider rider) {

        return pickupRequestRepository
                .existsByRiderRiderIdAndStatus(
                        rider.getRiderId(),
                        PickupRequestStatus.ACCEPTED
                );
    }

    // ==========================================
    // 12. VALIDATE REGISTRATION FIELDS
    // ==========================================

    private String requiredText(
            String value,
            String fieldName,
            int maxLength) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required");
        }

        String normalized = value.trim();

        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed "
                            + maxLength + " characters");
        }

        return normalized;
    }

    private String normalizeRequired(
            String value,
            String fieldName,
            int maxLength) {

        return requiredText(value, fieldName, maxLength)
                .toUpperCase(Locale.ROOT);
    }

    // ==========================================
    // 13. ENTITY TO RESPONSE DTO
    // ==========================================

    private RiderResponseDto mapToResponse(Rider rider) {

        return RiderResponseDto.builder()
                .riderId(rider.getRiderId())
                .userId(rider.getUser().getUserId())
                .riderName(rider.getUser().getName())
                .email(rider.getUser().getEmail())
                .mobileNumber(rider.getUser().getMobileNumber())
                .areaId(rider.getArea().getAreaId())
                .areaName(rider.getArea().getAreaName())
                .vehicleNumber(rider.getVehicleNumber())
                .vehicleType(rider.getVehicleType())
                .drivingLicenseNumber(
                        rider.getDrivingLicenseNumber())
                .status(rider.getStatus())
                .active(rider.getActive())
                .createdAt(rider.getCreatedAt())
                .updatedAt(rider.getUpdatedAt())
                .build();
    }
}