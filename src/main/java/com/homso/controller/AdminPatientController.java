package com.homso.controller;

import com.homso.dto.AdminPatientResponseDto;
import com.homso.service.AdminPatientService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/patients")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPatientController {

    private final AdminPatientService adminPatientService;

    // ==========================================
    // 1. GET ALL PATIENTS
    // ==========================================

    @GetMapping
    public ResponseEntity<Page<AdminPatientResponseDto>>
    getAllPatients(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("userId").descending()
        );

        return ResponseEntity.ok(
                adminPatientService.getAllPatients(pageable)
        );
    }

    // ==========================================
    // 2. SEARCH PATIENTS
    // ==========================================

    @GetMapping("/search")
    public ResponseEntity<Page<AdminPatientResponseDto>>
    searchPatients(

            @RequestParam String keyword,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("userId").descending()
        );

        return ResponseEntity.ok(
                adminPatientService.searchPatients(
                        keyword,
                        pageable
                )
        );
    }

    // ==========================================
    // 3. GET PATIENT BY ID
    // ==========================================

    @GetMapping("/{patientId}")
    public ResponseEntity<AdminPatientResponseDto>
    getPatientById(
            @PathVariable Long patientId) {

        return ResponseEntity.ok(
                adminPatientService.getPatientById(patientId)
        );
    }

    // ==========================================
    // 4. ACTIVATE PATIENT
    // ==========================================

    @PatchMapping("/{patientId}/activate")
    public ResponseEntity<AdminPatientResponseDto>
    activatePatient(
            @PathVariable Long patientId) {

        return ResponseEntity.ok(
                adminPatientService.activatePatient(patientId)
        );
    }

    // ==========================================
    // 5. DEACTIVATE PATIENT
    // ==========================================

    @PatchMapping("/{patientId}/deactivate")
    public ResponseEntity<AdminPatientResponseDto>
    deactivatePatient(
            @PathVariable Long patientId) {

        return ResponseEntity.ok(
                adminPatientService.deactivatePatient(patientId)
        );
    }
}