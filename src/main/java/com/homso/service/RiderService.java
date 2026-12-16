
package com.homso.service;

import com.homso.dto.RiderRequestDto;
import com.homso.dto.RiderResponseDto;
import com.homso.enums.RiderStatus;

import java.util.List;
import com.homso.dto.RiderLocationRequestDto;
import com.homso.dto.RiderLocationResponseDto;

public interface RiderService {
	
	RiderLocationResponseDto updateRiderLocation(
	        Long userId,
	        RiderLocationRequestDto request);

    RiderResponseDto registerRider(
            Long userId,
            RiderRequestDto request);

    RiderResponseDto getRiderById(Long riderId);

    RiderResponseDto getRiderByUserId(Long userId);

    List<RiderResponseDto> getAllRiders();

    List<RiderResponseDto> getOnlineRiders();

    RiderResponseDto updateRiderStatus(
            Long userId,
            RiderStatus status);

    RiderResponseDto updateRiderActiveStatus(
            Long riderId,
            Boolean active);
}
