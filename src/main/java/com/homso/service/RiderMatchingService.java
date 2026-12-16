
package com.homso.service;

import com.homso.dto.NearbyRiderDto;

import java.util.List;

public interface RiderMatchingService {

    List<NearbyRiderDto> findNearbyOnlineRiders(
            Double pickupLatitude,
            Double pickupLongitude);
}
