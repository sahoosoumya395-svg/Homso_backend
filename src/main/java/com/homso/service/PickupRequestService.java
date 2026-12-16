
package com.homso.service;

import com.homso.dto.PickupRequestDto;
import com.homso.dto.PickupResponseDto;

import java.util.List;

public interface PickupRequestService {

    PickupResponseDto createPickupRequest(
            Long patientId,
            PickupRequestDto request);

    PickupResponseDto getPickupRequestById(
            Long pickupRequestId,
            Long patientId);

    List<PickupResponseDto> getMyPickupRequests(
            Long patientId);

    PickupResponseDto cancelPickupRequest(
            Long pickupRequestId,
            Long patientId);
}
