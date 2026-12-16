package com.homso.dto;

import java.time.LocalDateTime;

import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JourneyNotificationDto {

    private Long pickupRequestId;

    private PickupJourneyStatus journeyStatus;

    private PickupRequestStatus pickupStatus;

    private LocalDateTime updatedAt;

    private String message;
}