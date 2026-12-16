package com.homso.dto;

import jakarta.validation.constraints.NotBlank;

public record OnlinePaymentVerificationDto(

        @NotBlank
        String orderId,

        @NotBlank
        String paymentId,

        @NotBlank
        String signature

) {
}