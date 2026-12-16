package com.homso.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;

public record PaymentResponseDto(

        Long paymentId,

        Long pickupRequestId,

        Long durationMinutes,

        BigDecimal amount,

        PaymentStatus status,

        PaymentMethod method,

        String gatewayOrderId,

        LocalDateTime paidAt

) {
}