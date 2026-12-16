package com.homso.service.impl;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.AdminPaymentDashboardDto;

import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;

import com.homso.repository.PaymentRepository;

import com.homso.service.AdminPaymentDashboardService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminPaymentDashboardServiceImpl
        implements AdminPaymentDashboardService {

    private final PaymentRepository paymentRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminPaymentDashboardDto getDashboardStatistics() {

        // ======================================
        // TOTAL PAYMENT COUNT
        // ======================================

        long totalPayments =
                paymentRepository.count();

        // ======================================
        // PAYMENT STATUS COUNTS
        // ======================================

        long successfulPayments =
                paymentRepository.countByStatus(
                        PaymentStatus.SUCCESS);

        long pendingPayments =
                paymentRepository.countByStatus(
                        PaymentStatus.PENDING);

        long initiatedPayments =
                paymentRepository.countByStatus(
                        PaymentStatus.INITIATED);

        long failedPayments =
                paymentRepository.countByStatus(
                        PaymentStatus.FAILED);

        // ======================================
        // TOTAL SUCCESSFUL REVENUE
        // ======================================

        BigDecimal totalRevenue =
                paymentRepository.sumRevenueByStatus(
                        PaymentStatus.SUCCESS);

        // ======================================
        // CASH REVENUE
        // ======================================

        BigDecimal cashRevenue =
                paymentRepository.sumRevenueByStatusAndMethod(
                        PaymentStatus.SUCCESS,
                        PaymentMethod.CASH);

        // ======================================
        // ONLINE REVENUE
        // ======================================

        BigDecimal onlineRevenue =
                paymentRepository.sumRevenueByStatusAndMethod(
                        PaymentStatus.SUCCESS,
                        PaymentMethod.ONLINE);

        // ======================================
        // BUILD DASHBOARD RESPONSE
        // ======================================

        return AdminPaymentDashboardDto.builder()

                .totalRevenue(
                        defaultZero(totalRevenue))

                .cashRevenue(
                        defaultZero(cashRevenue))

                .onlineRevenue(
                        defaultZero(onlineRevenue))

                .totalPayments(totalPayments)

                .successfulPayments(successfulPayments)

                .pendingPayments(pendingPayments)

                .initiatedPayments(initiatedPayments)

                .failedPayments(failedPayments)

                .build();
    }

    // ==========================================
    // NULL SAFETY
    // ==========================================

    private BigDecimal defaultZero(BigDecimal value) {

        return value != null
                ? value
                : BigDecimal.ZERO;
    }
}