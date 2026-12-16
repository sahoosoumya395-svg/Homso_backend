
package com.homso.service;

import java.util.List;

import com.homso.dto.PickupResponseDto;
import com.homso.dto.RiderDashboardDto;

public interface RiderPickupService {

    PickupResponseDto completePickup(
            Long pickupRequestId,
            Long riderId);

    List<PickupResponseDto> getPickupHistory(
            Long riderId);

    RiderDashboardDto getRiderDashboard(
            Long riderId);

    // Add this new method
    PickupResponseDto getPickupDetails(
            Long pickupRequestId,
            Long riderId);
}
