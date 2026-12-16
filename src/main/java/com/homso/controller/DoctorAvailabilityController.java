
package com.homso.controller;

import com.homso.dto.DoctorAvailabilityRequestDto;
import com.homso.dto.DoctorAvailabilityResponseDto;
import com.homso.service.DoctorAvailabilityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctor-availability")
@RequiredArgsConstructor
public class DoctorAvailabilityController {

    private final DoctorAvailabilityService availabilityService;

    // ADMIN: Add doctor availability
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorAvailabilityResponseDto> addAvailability(
            @Valid @RequestBody DoctorAvailabilityRequestDto request) {

        DoctorAvailabilityResponseDto response =
                availabilityService.addAvailability(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ADMIN: Get all schedules for a doctor
    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DoctorAvailabilityResponseDto>>
            getByDoctorId(@PathVariable Long doctorId) {

        return ResponseEntity.ok(
                availabilityService.getByDoctorId(doctorId));
    }

    // Get active schedules for a doctor
    @GetMapping("/doctor/{doctorId}/active")
    public ResponseEntity<List<DoctorAvailabilityResponseDto>>
            getActiveByDoctorId(@PathVariable Long doctorId) {

        return ResponseEntity.ok(
                availabilityService.getActiveByDoctorId(doctorId));
    }

    // ADMIN: Get availability by ID
    @GetMapping("/{availabilityId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorAvailabilityResponseDto> getById(
            @PathVariable Long availabilityId) {

        return ResponseEntity.ok(
                availabilityService.getById(availabilityId));
    }

    // ADMIN: Update availability
    @PutMapping("/{availabilityId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorAvailabilityResponseDto> updateAvailability(
            @PathVariable Long availabilityId,
            @Valid @RequestBody DoctorAvailabilityRequestDto request) {

        return ResponseEntity.ok(
                availabilityService.updateAvailability(
                        availabilityId, request));
    }

    // ADMIN: Deactivate availability
    @PatchMapping("/{availabilityId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateAvailability(
            @PathVariable Long availabilityId) {

        availabilityService.deactivateAvailability(availabilityId);

        return ResponseEntity.noContent().build();
    }
}
