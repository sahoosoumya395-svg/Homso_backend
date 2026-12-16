
package com.homso.service.impl;

import com.homso.dto.NearbyRiderDto;

import com.homso.entity.Rider;

import com.homso.enums.RiderStatus;
import com.homso.enums.PickupRequestStatus;

import com.homso.repository.RiderRepository;
import com.homso.repository.PickupRequestRepository;

import com.homso.service.RiderMatchingService;

import com.homso.util.DistanceUtil;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RiderMatchingServiceImpl
        implements RiderMatchingService {

    private static final double MAX_DISTANCE_KM = 5.0;

    private static final int LOCATION_VALID_MINUTES = 5;

    private final RiderRepository riderRepository;

    // NEW: Repository to check active pickups
    private final PickupRequestRepository pickupRequestRepository;

    @Override
    @Transactional(readOnly = true)
    public List<NearbyRiderDto> findNearbyOnlineRiders(
            Double pickupLatitude,
            Double pickupLongitude) {

        // 1. Validate pickup coordinates
        if (pickupLatitude == null
                || pickupLongitude == null
                || !Double.isFinite(pickupLatitude)
                || !Double.isFinite(pickupLongitude)
                || pickupLatitude < -90
                || pickupLatitude > 90
                || pickupLongitude < -180
                || pickupLongitude > 180) {

            throw new IllegalArgumentException(
                    "Invalid pickup coordinates");
        }

        // 2. Calculate GPS freshness cutoff
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime cutoff = now.minusMinutes(
                LOCATION_VALID_MINUTES);

        // 3. Find active ONLINE riders
        List<Rider> onlineRiders =
                riderRepository.findByStatusAndActiveTrue(
                        RiderStatus.ONLINE);

        // 4. Filter and sort eligible riders
        return onlineRiders.stream()

                // Rider account must be active
                .filter(rider ->
                        Boolean.TRUE.equals(
                                rider.getUser().getActive()))

                // Rider's area must be active
                .filter(rider ->
                        rider.getArea() != null
                        && Boolean.TRUE.equals(
                                rider.getArea().getActive()))

                // NEW: Exclude riders with an active pickup
                .filter(rider ->
                        !pickupRequestRepository
                                .existsByRiderRiderIdAndStatus(
                                        rider.getRiderId(),
                                        PickupRequestStatus.ACCEPTED
                                ))

                // GPS coordinates must exist
                .filter(rider ->
                        rider.getCurrentLatitude() != null
                        && rider.getCurrentLongitude() != null)

                // GPS coordinates must be valid
                .filter(rider ->
                        Double.isFinite(
                                rider.getCurrentLatitude())
                        && Double.isFinite(
                                rider.getCurrentLongitude())
                        && rider.getCurrentLatitude() >= -90
                        && rider.getCurrentLatitude() <= 90
                        && rider.getCurrentLongitude() >= -180
                        && rider.getCurrentLongitude() <= 180)

                // GPS update must be recent
                .filter(rider ->
                        rider.getLastLocationUpdatedAt() != null
                        && !rider.getLastLocationUpdatedAt()
                                .isBefore(cutoff)
                        && !rider.getLastLocationUpdatedAt()
                                .isAfter(now))

                // Calculate distance
                .map(rider -> NearbyRiderDto.builder()
                        .riderId(rider.getRiderId())
                        .distanceKm(
                                DistanceUtil.calculateDistance(
                                        pickupLatitude,
                                        pickupLongitude,
                                        rider.getCurrentLatitude(),
                                        rider.getCurrentLongitude()))
                        .build())

                // Only riders within 5 km
                .filter(rider ->
                        rider.getDistanceKm() <= MAX_DISTANCE_KM)

                // Nearest rider first
                .sorted(Comparator.comparing(
                        NearbyRiderDto::getDistanceKm))

                .toList();
    }
}
