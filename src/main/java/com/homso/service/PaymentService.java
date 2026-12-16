package com.homso.service;

import java.util.List;
import java.util.Map;

import com.homso.dto.OnlinePaymentVerificationDto;
import com.homso.dto.PaymentResponseDto;

public interface PaymentService {

    PaymentResponseDto getBill(
            Long pickupId,
            String email
    );

    List<PaymentResponseDto> myBills(
            String email
    );

    Map<String, Object> initiateOnline(
            Long pickupId,
            String email
    );

    PaymentResponseDto verifyOnline(
            Long pickupId,
            String email,
            OnlinePaymentVerificationDto request
    );

    PaymentResponseDto selectCash(
            Long pickupId,
            String email
    );

    PaymentResponseDto confirmCash(
            Long pickupId,
            String adminEmail
    );

    void generateBill(Long pickupId);
}