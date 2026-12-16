package com.homso.controller;

import com.homso.dto.AdminPickupResponseDto;

import com.homso.enums.PickupRequestStatus;

import com.homso.service.AdminPickupService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/pickups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPickupController {

    private final AdminPickupService adminPickupService;

    // ==========================================
    // 1. GET ALL PICKUPS
    // ==========================================

    @GetMapping
    public ResponseEntity<Page<AdminPickupResponseDto>>
    getAllPickups(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminPickupService.getAllPickups(pageable)
        );
    }

    // ==========================================
    // 2. GET PICKUP BY ID
    // ==========================================

    @GetMapping("/{pickupId}")
    public ResponseEntity<AdminPickupResponseDto>
    getPickupById(
            @PathVariable Long pickupId) {

        return ResponseEntity.ok(
                adminPickupService.getPickupById(pickupId)
        );
    }

    // ==========================================
    // 3. SEARCH PICKUPS
    // ==========================================

    @GetMapping("/search")
    public ResponseEntity<Page<AdminPickupResponseDto>>
    searchPickups(

            @RequestParam String keyword,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminPickupService.searchPickups(
                        keyword,
                        pageable)
        );
    }

    // ==========================================
    // 4. FILTER BY STATUS
    // ==========================================

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<AdminPickupResponseDto>>
    getPickupsByStatus(

            @PathVariable PickupRequestStatus status,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminPickupService.getPickupsByStatus(
                        status,
                        pageable)
        );
    }

    // ==========================================
    // 5. FILTER BY RIDER
    // ==========================================

    @GetMapping("/rider/{riderId}")
    public ResponseEntity<Page<AdminPickupResponseDto>>
    getPickupsByRider(

            @PathVariable Long riderId,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminPickupService.getPickupsByRider(
                        riderId,
                        pageable)
        );
    }

    // ==========================================
    // 6. FILTER BY PATIENT
    // ==========================================

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<Page<AdminPickupResponseDto>>
    getPickupsByPatient(

            @PathVariable Long patientId,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminPickupService.getPickupsByPatient(
                        patientId,
                        pageable)
        );
    }

    // ==========================================
    // 7. PAGINATION HELPER
    // ==========================================

    private Pageable createPageable(
            int page,
            int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        return PageRequest.of(
                page,
                size,
                Sort.by("pickupRequestId").descending()
        );
    }
}