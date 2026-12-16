package com.homso.dto;

import com.homso.enums.PickupJourneyStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JourneyUpdateRequestDto {

    @NotNull(message = "Journey status is required")
    private PickupJourneyStatus journeyStatus;

    @Size(max = 500)
    private String remarks;
}