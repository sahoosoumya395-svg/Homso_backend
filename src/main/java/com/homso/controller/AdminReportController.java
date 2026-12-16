package com.homso.controller;

import com.homso.dto.*;
import com.homso.service.AdminReportService;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final AdminReportService adminReportService;

    // ==========================================
    // 1. OVERVIEW
    // ==========================================

    @GetMapping("/overview")
    public ResponseEntity<AdminDashboardDto> getOverview() {

        return ResponseEntity.ok(
                adminReportService.getOverview());
    }

    // ==========================================
    // 2. APPOINTMENT REPORT
    // ==========================================

    @GetMapping("/appointments")
    public ResponseEntity<AdminAppointmentReportDto>
    getAppointmentReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return ResponseEntity.ok(
                adminReportService.getAppointmentReport(
                        fromDate,
                        toDate));
    }

    // ==========================================
    // 3. PICKUP REPORT
    // ==========================================

    @GetMapping("/pickups")
    public ResponseEntity<AdminPickupReportDto>
    getPickupReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return ResponseEntity.ok(
                adminReportService.getPickupReport(
                        fromDate,
                        toDate));
    }

    // ==========================================
    // 4. RIDER PERFORMANCE
    // ==========================================

    @GetMapping("/riders")
    public ResponseEntity<List<AdminRiderPerformanceDto>>
    getRiderPerformance(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return ResponseEntity.ok(
                adminReportService.getRiderPerformance(
                        fromDate,
                        toDate));
    }

    // ==========================================
    // 5. DAILY REPORT
    // ==========================================

    @GetMapping("/daily")
    public ResponseEntity<List<AdminDailyReportDto>>
    getDailyReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return ResponseEntity.ok(
                adminReportService.getDailyReport(
                        fromDate,
                        toDate));
    }
}