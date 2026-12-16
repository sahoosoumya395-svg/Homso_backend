package com.homso.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.AdminPaymentResponseDto;
import com.homso.entity.Payment;
import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;
import com.homso.repository.PaymentRepository;
import com.homso.service.AdminPaymentManagementService;
import com.homso.specification.PaymentSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminPaymentManagementServiceImpl
        implements AdminPaymentManagementService {

    private final PaymentRepository paymentRepository;

    // ==========================================
    // GET ALL PAYMENTS WITH FILTERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPaymentResponseDto> getAllPayments(
            PaymentStatus status,
            PaymentMethod method,
            Long patientId,
            Pageable pageable) {

        Page<Payment> payments = paymentRepository.findAll(
                PaymentSpecification.filterPayments(
                        status,
                        method,
                        patientId),
                pageable
        );

        return payments.map(this::mapToDto);
    }

    // ==========================================
    // GET PAYMENT DETAILS BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public AdminPaymentResponseDto getPaymentById(Long paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Payment not found: " + paymentId
                        )
                );

        return mapToDto(payment);
    }

    // ==========================================
    // ENTITY TO DTO MAPPING
    // ==========================================

    private AdminPaymentResponseDto mapToDto(Payment payment) {

        var pickup = payment.getPickup();
        var patient = pickup.getPatient();

        return AdminPaymentResponseDto.builder()

                .paymentId(payment.getPaymentId())

                .pickupRequestId(pickup.getPickupRequestId())

                .patientId(patient.getUserId())

                .patientName(patient.getName())

                .amount(payment.getAmount())

                .status(payment.getStatus())

                .method(payment.getMethod())

                .durationMinutes(payment.getDurationMinutes())

                .startedAt(payment.getStartedAt())

                .endedAt(payment.getEndedAt())

                .gatewayOrderId(payment.getGatewayOrderId())

                .gatewayPaymentId(payment.getGatewayPaymentId())

                .paidAt(payment.getPaidAt())

                .createdAt(payment.getCreatedAt())

                .build();
    }
}