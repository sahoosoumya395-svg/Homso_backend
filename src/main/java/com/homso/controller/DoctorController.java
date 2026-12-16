
package com.homso.controller;

import com.homso.dto.DoctorRequestDto;
import com.homso.dto.DoctorResponseDto;
import com.homso.service.DoctorService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    // Register a doctor - ADMIN only
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorResponseDto> registerDoctor(
            @Valid @RequestBody DoctorRequestDto request) {

        DoctorResponseDto response =
                doctorService.registerDoctor(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get doctor by ID
    @GetMapping("/{doctorId}")
    public ResponseEntity<DoctorResponseDto> getDoctorById(
            @PathVariable Long doctorId) {

        return ResponseEntity.ok(
                doctorService.getDoctorById(doctorId));
    }

    // Get all doctors
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DoctorResponseDto>> getAllDoctors() {

        return ResponseEntity.ok(
                doctorService.getAllDoctors());
    }

    // Get all active doctors
    @GetMapping("/active")
    public ResponseEntity<List<DoctorResponseDto>> getActiveDoctors() {

        return ResponseEntity.ok(
                doctorService.getActiveDoctors());
    }

    // Search doctors by area
    @GetMapping("/area/{areaId}")
    public ResponseEntity<List<DoctorResponseDto>> getDoctorsByArea(
            @PathVariable Long areaId) {

        return ResponseEntity.ok(
                doctorService.getDoctorsByArea(areaId));
    }

    // Search doctors by specialization
    @GetMapping("/specialization")
    public ResponseEntity<List<DoctorResponseDto>>
            getDoctorsBySpecialization(
                    @RequestParam String specialization) {

        return ResponseEntity.ok(
                doctorService.getDoctorsBySpecialization(
                        specialization));
    }

    // Update doctor - ADMIN only
    @PutMapping("/{doctorId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorResponseDto> updateDoctor(
            @PathVariable Long doctorId,
            @Valid @RequestBody DoctorRequestDto request) {

        return ResponseEntity.ok(
                doctorService.updateDoctor(doctorId, request));
    }

    // Deactivate doctor - ADMIN only
    @PatchMapping("/{doctorId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateDoctor(
            @PathVariable Long doctorId) {

        doctorService.deactivateDoctor(doctorId);

        return ResponseEntity.noContent().build();
    }
}
