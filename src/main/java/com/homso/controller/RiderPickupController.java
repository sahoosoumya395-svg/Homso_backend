package com.homso.controller;

import com.homso.dto.PickupResponseDto;
import com.homso.entity.Rider;
import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;
import com.homso.service.RiderPickupService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.homso.dto.RiderDashboardDto;

@RestController
@RequestMapping("/api/rider/pickups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('RIDER')")
public class RiderPickupController {

    private final RiderPickupService riderPickupService;
    private final UserRepository userRepository;
    private final RiderRepository riderRepository;

    @PatchMapping("/{pickupRequestId}/complete")
    public ResponseEntity<PickupResponseDto> completePickup(
            @PathVariable Long pickupRequestId,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authentication required");
        }

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"));

        if (user.getRole() != RoleType.RIDER
                || !Boolean.TRUE.equals(user.getActive())) {
            throw new AccessDeniedException(
                    "Active rider account required");
        }

        Rider rider = riderRepository
                .findByUserUserId(user.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider profile not found"));

        if (!Boolean.TRUE.equals(rider.getActive())) {
            throw new AccessDeniedException(
                    "Rider profile is inactive");
        }

        PickupResponseDto response =
                riderPickupService.completePickup(
                        pickupRequestId,
                        rider.getRiderId());

        return ResponseEntity.ok(response);
    }
    

@GetMapping("/history")
public ResponseEntity<List<PickupResponseDto>>
        getPickupHistory(Authentication authentication) {

    Long riderId = getAuthenticatedRiderId(authentication);

    return ResponseEntity.ok(
            riderPickupService.getPickupHistory(riderId)
    );
}



private Long getAuthenticatedRiderId(
        Authentication authentication) {

    if (authentication == null
            || !authentication.isAuthenticated()) {
        throw new AccessDeniedException(
                "Authentication required");
    }

    User user = userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                    new AccessDeniedException(
                            "Authenticated user not found"));

    if (user.getRole() != RoleType.RIDER
            || !Boolean.TRUE.equals(user.getActive())) {
        throw new AccessDeniedException(
                "Active rider account required");
    }

    Rider rider = riderRepository
            .findByUserUserId(user.getUserId())
            .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Rider profile not found"));

    if (!Boolean.TRUE.equals(rider.getActive())) {
        throw new AccessDeniedException(
                "Rider profile is inactive");
    }

    return rider.getRiderId();
}


@GetMapping("/dashboard")
public ResponseEntity<RiderDashboardDto> getDashboard(
        Authentication authentication) {

    Long riderId =
            getAuthenticatedRiderId(authentication);

    return ResponseEntity.ok(
            riderPickupService.getRiderDashboard(riderId)
    );
}



@GetMapping("/{pickupRequestId}")
public ResponseEntity<PickupResponseDto> getPickupDetails(
        @PathVariable Long pickupRequestId,
        Authentication authentication) {

    Long riderId =
            getAuthenticatedRiderId(authentication);

    PickupResponseDto response =
            riderPickupService.getPickupDetails(
                    pickupRequestId,
                    riderId
            );

    return ResponseEntity.ok(response);
}

    
    
}