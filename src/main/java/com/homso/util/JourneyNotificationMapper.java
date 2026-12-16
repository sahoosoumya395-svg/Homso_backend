package com.homso.util;

import org.springframework.stereotype.Component;

import com.homso.dto.JourneyNotificationDto;
import com.homso.entity.PickupRequest;

@Component
public class JourneyNotificationMapper {

    public JourneyNotificationDto toNotification(
            PickupRequest pickup) {

        if (pickup == null) {
            throw new IllegalArgumentException(
                    "Pickup request cannot be null"
            );
        }

        return JourneyNotificationDto.builder()
                .pickupRequestId(
                        pickup.getPickupRequestId()
                )
                .journeyStatus(
                        pickup.getJourneyStatus()
                )
                .pickupStatus(
                        pickup.getStatus()
                )
                .updatedAt(
                        pickup.getJourneyUpdatedAt()
                )
                .message(
                        createMessage(pickup)
                )
                .build();
    }

    private String createMessage(PickupRequest pickup) {

        if (pickup.getJourneyStatus() == null) {
            return "Journey has not started";
        }

        return switch (pickup.getJourneyStatus()) {

            case RIDER_ASSIGNED ->
                    "A rider has been assigned to your pickup";

            case RIDER_ON_THE_WAY ->
                    "Your rider is on the way";

            case RIDER_ARRIVED ->
                    "Your rider has arrived";

            case PATIENT_PICKED_UP ->
                    "Patient pickup completed";

            case REACHED_HOSPITAL ->
                    "You have reached the hospital";

            case CONSULTATION_IN_PROGRESS ->
                    "Doctor consultation is in progress";

            case CONSULTATION_COMPLETED ->
                    "Doctor consultation completed";

            case RETURN_JOURNEY_STARTED ->
                    "Your return journey has started";

            case PATIENT_DROPPED_HOME ->
                    "You have reached home";

            case JOURNEY_COMPLETED ->
                    "Your hospital journey has been completed";
        };
    }
}