package com.homso.event;

import java.time.LocalDateTime;

public record RiderLocationUpdatedEvent(
        Long riderId,
        Double latitude,
        Double longitude,
        LocalDateTime updatedAt
) {
}