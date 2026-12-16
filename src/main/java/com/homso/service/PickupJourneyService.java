package com.homso.service;

import com.homso.dto.JourneyUpdateRequestDto;
import com.homso.dto.PickupJourneyResponseDto;

public interface PickupJourneyService {

    PickupJourneyResponseDto updateJourney(
            Long pickupRequestId,
            Long riderId,
            JourneyUpdateRequestDto request
    );

    PickupJourneyResponseDto getJourneyForRider(
            Long pickupRequestId,
            Long riderId
    );

    PickupJourneyResponseDto getJourneyForPatient(
            Long pickupRequestId,
            Long patientId
    );

    void initializeJourney(Long pickupRequestId);

    void completeJourney(Long pickupRequestId);
}