package com.homso.dto;

import com.homso.enums.RiderOfferStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiderPickupOfferResponseDto {

    private Long offerId;

    private String patientName;

    private Double distanceKm;

    private RiderOfferStatus status;

    private LocalDateTime offeredAt;

    private LocalDateTime expiresAt;
}