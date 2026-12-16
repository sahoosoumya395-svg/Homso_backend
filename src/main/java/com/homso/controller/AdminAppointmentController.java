package com.homso.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import com.homso.dto.AdminAppointmentResponseDto;
import com.homso.enums.AppointmentStatus;
import com.homso.service.AdminAppointmentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/appointments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAppointmentController {

    private final AdminAppointmentService adminAppointmentService;

    // ==========================================
    // 1. GET ALL APPOINTMENTS
    // ==========================================

    @GetMapping
    public ResponseEntity<Page<AdminAppointmentResponseDto>>
    getAllAppointments(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminAppointmentService.getAllAppointments(pageable)
        );
    }

    // ==========================================
    // 2. GET APPOINTMENT BY ID
    // ==========================================

    @GetMapping("/{appointmentId}")
    public ResponseEntity<AdminAppointmentResponseDto>
    getAppointmentById(
            @PathVariable Long appointmentId) {

        return ResponseEntity.ok(
                adminAppointmentService.getAppointmentById(
                        appointmentId)
        );
    }

    // ==========================================
    // 3. SEARCH APPOINTMENTS
    // ==========================================

    @GetMapping("/search")
    public ResponseEntity<Page<AdminAppointmentResponseDto>>
    searchAppointments(

            @RequestParam String keyword,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminAppointmentService.searchAppointments(
                        keyword,
                        pageable)
        );
    }

    // ==========================================
    // 4. FILTER BY STATUS
    // ==========================================

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<AdminAppointmentResponseDto>>
    getAppointmentsByStatus(

            @PathVariable AppointmentStatus status,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminAppointmentService.getAppointmentsByStatus(
                        status,
                        pageable)
        );
    }

    // ==========================================
    // 5. FILTER BY DATE
    // ==========================================

    @GetMapping("/date/{date}")
    public ResponseEntity<Page<AdminAppointmentResponseDto>>
    getAppointmentsByDate(

            @PathVariable
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = createPageable(page, size);

        return ResponseEntity.ok(
                adminAppointmentService.getAppointmentsByDate(
                        date,
                        pageable)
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
                Sort.by("appointmentId").descending()
        );
    }
}