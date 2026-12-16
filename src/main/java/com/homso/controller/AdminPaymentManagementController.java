package com.homso.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.homso.dto.AdminPaymentResponseDto;
import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;
import com.homso.service.AdminPaymentManagementService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentManagementController {

    private final AdminPaymentManagementService paymentService;

    // ==========================================
    // GET ALL PAYMENTS
    // ==========================================

    @GetMapping
    public ResponseEntity<Page<AdminPaymentResponseDto>> getAllPayments(

            @RequestParam(required = false)
            PaymentStatus status,

            @RequestParam(required = false)
            PaymentMethod method,

            @RequestParam(required = false)
            Long patientId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "createdAt")
            String sortBy,

            @RequestParam(defaultValue = "desc")
            String direction) {

        // Prevent invalid pagination parameters
        if (page < 0 || size < 1 || size > 100) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Page must be >= 0 and size must be between 1 and 100"
            );
        }

        // Restrict sorting to supported fields
        if (!java.util.Set.of(
                "paymentId", "amount", "status",
                "method", "createdAt", "paidAt"
        ).contains(sortBy)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Unsupported sort field: " + sortBy
            );
        }

        Sort sort = Sort.by(
                direction.equalsIgnoreCase("asc")
                        ? Sort.Direction.ASC
                        : Sort.Direction.DESC,
                sortBy
        );

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<AdminPaymentResponseDto> response =
                paymentService.getAllPayments(
                        status,
                        method,
                        patientId,
                        pageable
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET PAYMENT BY ID
    // ==========================================

    @GetMapping("/{paymentId}")
    public ResponseEntity<AdminPaymentResponseDto> getPaymentById(
            @PathVariable Long paymentId) {

        AdminPaymentResponseDto response =
                paymentService.getPaymentById(paymentId);

        return ResponseEntity.ok(response);
    }
}