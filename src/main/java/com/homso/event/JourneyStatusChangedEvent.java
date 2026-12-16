package com.homso.event;

import java.time.LocalDateTime;

import com.homso.enums.PickupJourneyStatus;

public record JourneyStatusChangedEvent(
        Long pickupRequestId,
        Long patientId,
        String patientEmail,
        PickupJourneyStatus journeyStatus,
        LocalDateTime updatedAt,
        String remarks
) {
}