package com.homso.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import com.homso.dto.OnlinePaymentVerificationDto;
import com.homso.dto.PaymentResponseDto;

import com.homso.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    // ==========================================
    // 1. GET FINAL BILL
    // ==========================================

    @GetMapping("/pickup/{id}/bill")
    @PreAuthorize("hasRole('PATIENT')")
    public PaymentResponseDto getBill(
            @PathVariable Long id,
            Authentication authentication) {

        return paymentService.getBill(
                id,
                authentication.getName()
        );
    }

    // ==========================================
    // 2. PATIENT PAYMENT HISTORY
    // ==========================================

    @GetMapping("/mine")
    @PreAuthorize("hasRole('PATIENT')")
    public List<PaymentResponseDto> myBills(
            Authentication authentication) {

        return paymentService.myBills(
                authentication.getName()
        );
    }

    // ==========================================
    // 3. SELECT CASH PAYMENT
    // ==========================================

    @PostMapping("/pickup/{id}/cash")
    @PreAuthorize("hasRole('PATIENT')")
    public PaymentResponseDto selectCash(
            @PathVariable Long id,
            Authentication authentication) {

        return paymentService.selectCash(
                id,
                authentication.getName()
        );
    }

    // ==========================================
    // 4. CREATE ONLINE PAYMENT ORDER
    // ==========================================

    @PostMapping("/pickup/{id}/online/order")
    @PreAuthorize("hasRole('PATIENT')")
    public Map<String, Object> createOrder(
            @PathVariable Long id,
            Authentication authentication) {

        return paymentService.initiateOnline(
                id,
                authentication.getName()
        );
    }

    // ==========================================
    // 5. VERIFY ONLINE PAYMENT
    // ==========================================

    @PostMapping("/pickup/{id}/online/verify")
    @PreAuthorize("hasRole('PATIENT')")
    public PaymentResponseDto verifyPayment(
            @PathVariable Long id,
            @Valid @RequestBody
            OnlinePaymentVerificationDto request,
            Authentication authentication) {

        return paymentService.verifyOnline(
                id,
                authentication.getName(),
                request
        );
    }

    // ==========================================
    // 6. ADMIN CONFIRMS CASH COLLECTION
    // ==========================================

    @PostMapping("/admin/pickup/{id}/confirm-cash")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponseDto confirmCash(
            @PathVariable Long id,
            Authentication authentication) {

        return paymentService.confirmCash(
                id,
                authentication.getName()
        );
    }
}