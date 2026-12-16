
package com.homso.controller;

import com.homso.dto.PickupRequestDto;
import com.homso.dto.PickupResponseDto;

import com.homso.entity.User;
import com.homso.enums.RoleType;

import com.homso.repository.UserRepository;
import com.homso.service.PickupRequestService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/pickup-requests")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class PickupRequestController {
    private final PickupRequestService pickupRequestService;
    private final UserRepository userRepository;

    // PATIENT: Create pickup request
    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<PickupResponseDto> createPickupRequest(
            @Valid @RequestBody PickupRequestDto request,
            Authentication authentication) {

        Long patientId = getAuthenticatedPatientId(authentication);

        PickupResponseDto response =
                pickupRequestService.createPickupRequest(
                        patientId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // PATIENT: Get all own pickup requests
    @GetMapping("/me")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<PickupResponseDto>>
            getMyPickupRequests(Authentication authentication) {

        Long patientId = getAuthenticatedPatientId(authentication);

        return ResponseEntity.ok(
                pickupRequestService.getMyPickupRequests(patientId));
    }

    // PATIENT: Get own pickup request by ID
    @GetMapping("/{pickupRequestId}")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<PickupResponseDto> getPickupRequestById(
            @PathVariable Long pickupRequestId,
            Authentication authentication) {

        Long patientId = getAuthenticatedPatientId(authentication);

        return ResponseEntity.ok(
                pickupRequestService.getPickupRequestById(
                        pickupRequestId, patientId));
    }

    // PATIENT: Cancel pending pickup request
    @PatchMapping("/{pickupRequestId}/cancel")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<PickupResponseDto> cancelPickupRequest(
            @PathVariable Long pickupRequestId,
            Authentication authentication) {

        Long patientId = getAuthenticatedPatientId(authentication);

        return ResponseEntity.ok(
                pickupRequestService.cancelPickupRequest(
                        pickupRequestId, patientId));
    }

    // Get authenticated patient from JWT identity
    private Long getAuthenticatedPatientId(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"));

        if (user.getRole() != RoleType.PATIENT) {
            throw new AccessDeniedException(
                    "Only patients can access pickup requests");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccessDeniedException(
                    "Patient account is inactive");
        }

        return user.getUserId();
    }
}
