package com.homso.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PickupJourneyResponseDto {

    private Long pickupRequestId;

    private Long patientId;

    private String patientName;

    private Long riderId;

    private String riderName;

    private PickupRequestStatus pickupStatus;

    private PickupJourneyStatus journeyStatus;

    private LocalDateTime journeyUpdatedAt;

    private List<JourneyHistoryResponseDto> history;
}