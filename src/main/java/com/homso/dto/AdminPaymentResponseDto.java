package com.homso.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminPaymentResponseDto {

    private Long paymentId;

    private Long pickupRequestId;

    private Long patientId;

    private String patientName;

    private BigDecimal amount;

    private PaymentStatus status;

    private PaymentMethod method;

    private Long durationMinutes;

    private LocalDateTime startedAt;

    private LocalDateTime endedAt;

    private String gatewayOrderId;

    private String gatewayPaymentId;

    private LocalDateTime paidAt;

    private LocalDateTime createdAt;
}