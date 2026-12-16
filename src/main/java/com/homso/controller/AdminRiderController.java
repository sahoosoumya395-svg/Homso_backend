package com.homso.controller;

import com.homso.dto.AdminRiderResponseDto;
import com.homso.service.AdminRiderService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/riders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminRiderController {

    private final AdminRiderService adminRiderService;

    // ==========================================
    // 1. GET ALL RIDERS
    // ==========================================

    @GetMapping
    public ResponseEntity<Page<AdminRiderResponseDto>>
    getAllRiders(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminRiderService.getAllRiders(pageable)
        );
    }

    // ==========================================
    // 2. GET RIDER BY ID
    // ==========================================

    @GetMapping("/{riderId}")
    public ResponseEntity<AdminRiderResponseDto>
    getRiderById(
            @PathVariable Long riderId) {

        return ResponseEntity.ok(
                adminRiderService.getRiderById(riderId)
        );
    }

    // ==========================================
    // 3. SEARCH RIDERS
    // ==========================================

    @GetMapping("/search")
    public ResponseEntity<Page<AdminRiderResponseDto>>
    searchRiders(

            @RequestParam String keyword,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminRiderService.searchRiders(
                        keyword,
                        pageable
                )
        );
    }

    // ==========================================
    // 4. ACTIVATE RIDER
    // ==========================================

    @PatchMapping("/{riderId}/activate")
    public ResponseEntity<AdminRiderResponseDto>
    activateRider(
            @PathVariable Long riderId) {

        return ResponseEntity.ok(
                adminRiderService.activateRider(riderId)
        );
    }

    // ==========================================
    // 5. DEACTIVATE RIDER
    // ==========================================

    @PatchMapping("/{riderId}/deactivate")
    public ResponseEntity<AdminRiderResponseDto>
    deactivateRider(
            @PathVariable Long riderId) {

        return ResponseEntity.ok(
                adminRiderService.deactivateRider(riderId)
        );
    }

    // ==========================================
    // 6. PAGINATION HELPER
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
                Sort.by("riderId").descending()
        );
    }
}