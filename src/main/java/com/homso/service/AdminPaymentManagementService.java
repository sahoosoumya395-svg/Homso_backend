package com.homso.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.homso.dto.AdminPaymentResponseDto;
import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;

public interface AdminPaymentManagementService {

    Page<AdminPaymentResponseDto> getAllPayments(
            PaymentStatus status,
            PaymentMethod method,
            Long patientId,
            Pageable pageable
    );

    AdminPaymentResponseDto getPaymentById(Long paymentId);
}