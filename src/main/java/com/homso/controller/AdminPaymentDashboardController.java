package com.homso.controller;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.homso.dto.AdminPaymentDashboardDto;

import com.homso.service.AdminPaymentDashboardService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
public class AdminPaymentDashboardController {

    private final AdminPaymentDashboardService
            adminPaymentDashboardService;

    // ==========================================
    // ADMIN PAYMENT DASHBOARD
    // ==========================================

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminPaymentDashboardDto>
            getPaymentDashboard() {

        AdminPaymentDashboardDto response =
                adminPaymentDashboardService
                        .getDashboardStatistics();

        return ResponseEntity.ok(response);
    }
}