package com.homso.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.homso.dto.JourneyUpdateRequestDto;
import com.homso.dto.PickupJourneyResponseDto;

import com.homso.entity.Rider;
import com.homso.entity.User;

import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;

import com.homso.service.PickupJourneyService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/journey")
@RequiredArgsConstructor
public class PickupJourneyController {

    private final PickupJourneyService journeyService;

    private final UserRepository userRepository;

    private final RiderRepository riderRepository;

    // ==========================================
    // RESOLVE AUTHENTICATED USER
    // ==========================================

    private User getCurrentUser(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"
                        )
                );
    }

    // ==========================================
    // RESOLVE AUTHENTICATED RIDER
    // ==========================================

    private Rider getCurrentRider(Authentication authentication) {

        User user = getCurrentUser(authentication);

        return riderRepository
                .findByUserUserId(user.getUserId())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Rider profile not found"
                        )
                );
    }

    // ==========================================
    // 1. RIDER UPDATE JOURNEY
    // ==========================================

    @PutMapping("/{pickupRequestId}/status")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<PickupJourneyResponseDto> updateJourney(
            @PathVariable Long pickupRequestId,
            @Valid @RequestBody JourneyUpdateRequestDto request,
            Authentication authentication) {

        Rider rider = getCurrentRider(authentication);

        return ResponseEntity.ok(
                journeyService.updateJourney(
                        pickupRequestId,
                        rider.getRiderId(),
                        request
                )
        );
    }

    // ==========================================
    // 2. RIDER VIEW JOURNEY
    // ==========================================

    @GetMapping("/rider/{pickupRequestId}")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<PickupJourneyResponseDto> getRiderJourney(
            @PathVariable Long pickupRequestId,
            Authentication authentication) {

        Rider rider = getCurrentRider(authentication);

        return ResponseEntity.ok(
                journeyService.getJourneyForRider(
                        pickupRequestId,
                        rider.getRiderId()
                )
        );
    }

    // ==========================================
    // 3. PATIENT VIEW JOURNEY
    // ==========================================

    @GetMapping("/patient/{pickupRequestId}")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<PickupJourneyResponseDto> getPatientJourney(
            @PathVariable Long pickupRequestId,
            Authentication authentication) {

        User patient = getCurrentUser(authentication);

        return ResponseEntity.ok(
                journeyService.getJourneyForPatient(
                        pickupRequestId,
                        patient.getUserId()
                )
        );
    }
}