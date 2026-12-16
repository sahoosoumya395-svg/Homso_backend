package com.homso.dto;

import java.time.LocalDateTime;

import com.homso.enums.PickupJourneyStatus;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JourneyHistoryResponseDto {

    private Long historyId;

    private PickupJourneyStatus journeyStatus;

    private LocalDateTime updatedAt;

    private String remarks;
}