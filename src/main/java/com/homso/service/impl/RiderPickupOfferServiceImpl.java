package com.homso.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.NearbyRiderDto;
import com.homso.dto.RiderPickupOfferResponseDto;

import com.homso.entity.PickupJourneyHistory;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.entity.RiderPickupOffer;

import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderOfferStatus;
import com.homso.enums.RiderStatus;

import com.homso.event.JourneyStatusChangedEvent;

import com.homso.repository.PickupJourneyHistoryRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderPickupOfferRepository;
import com.homso.repository.RiderRepository;

import com.homso.service.RiderMatchingService;
import com.homso.service.RiderPickupOfferService;

import com.homso.util.DistanceUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiderPickupOfferServiceImpl
        implements RiderPickupOfferService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int OFFER_EXPIRY_SECONDS = 30;

    private static final int LOCATION_VALID_MINUTES = 5;

    private static final double MAX_DISTANCE_KM = 5.0;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final RiderPickupOfferRepository offerRepository;

    private final PickupRequestRepository pickupRequestRepository;

    private final RiderRepository riderRepository;

    private final RiderMatchingService riderMatchingService;

    // Phase 6.4 - Journey History
    private final PickupJourneyHistoryRepository journeyHistoryRepository;

    // Phase 6.5 - Real-Time Journey Notifications
    private final ApplicationEventPublisher eventPublisher;

    // ==========================================
    // 1. DISPATCH OFFER
    // ==========================================

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void dispatchOffer(Long pickupRequestId) {

        PickupRequest pickup = lockPickupRequest(pickupRequestId);

        // Expire outdated pending offers
        expirePendingOffers(pickup);

        // Dispatch offer to next eligible rider
        dispatchNextRider(pickup);
    }

    // ==========================================
    // 2. DISPATCH NEXT RIDER
    // ==========================================

    private void dispatchNextRider(PickupRequest pickup) {

        // Only pending pickups can receive offers
        if (pickup.getStatus() != PickupRequestStatus.PENDING
                || pickup.getRider() != null) {

            return;
        }

        // Prevent multiple pending offers
        if (offerRepository.existsByPickupRequestAndStatus(
                pickup,
                RiderOfferStatus.PENDING)) {

            return;
        }

        // Find nearby online riders
        List<NearbyRiderDto> nearbyRiders =
                riderMatchingService.findNearbyOnlineRiders(
                        pickup.getPickupLatitude(),
                        pickup.getPickupLongitude()
                );

        for (NearbyRiderDto nearby : nearbyRiders) {

            // Lock rider before checking availability
            Rider rider = riderRepository
                    .lockByRiderId(nearby.getRiderId())
                    .orElse(null);

            if (rider == null) {
                continue;
            }

            // Recheck rider eligibility
            if (!isRiderEligible(rider, pickup)) {
                continue;
            }

            // Prevent duplicate offer to same rider
            if (offerRepository.existsByPickupRequestAndRider(
                    pickup,
                    rider)) {

                continue;
            }

            // Rider cannot have another pending offer
            if (offerRepository.existsByRiderAndStatus(
                    rider,
                    RiderOfferStatus.PENDING)) {

                continue;
            }

            LocalDateTime now = LocalDateTime.now();

            double distanceKm = DistanceUtil.calculateDistance(
                    pickup.getPickupLatitude(),
                    pickup.getPickupLongitude(),
                    rider.getCurrentLatitude(),
                    rider.getCurrentLongitude()
            );

            RiderPickupOffer offer =
                    RiderPickupOffer.builder()
                            .pickupRequest(pickup)
                            .rider(rider)
                            .distanceKm(distanceKm)
                            .status(RiderOfferStatus.PENDING)
                            .offeredAt(now)
                            .expiresAt(
                                    now.plusSeconds(
                                            OFFER_EXPIRY_SECONDS
                                    )
                            )
                            .build();

            offerRepository.saveAndFlush(offer);

            log.info(
                    "Pickup offer created: pickupId={}, riderId={}",
                    pickup.getPickupRequestId(),
                    rider.getRiderId()
            );

            // Only one offer at a time
            return;
        }

        log.info(
                "No eligible rider found for pickup {}",
                pickup.getPickupRequestId()
        );
    }

    // ==========================================
    // 3. EXPIRE OLD PENDING OFFERS
    // ==========================================

    private void expirePendingOffers(PickupRequest pickup) {

        LocalDateTime now = LocalDateTime.now();

        List<RiderPickupOffer> pendingOffers =
                offerRepository.findByPickupRequestAndStatus(
                        pickup,
                        RiderOfferStatus.PENDING
                );

        boolean updated = false;

        for (RiderPickupOffer offer : pendingOffers) {

            if (offer.getExpiresAt() == null
                    || !offer.getExpiresAt().isAfter(now)) {

                offer.setStatus(RiderOfferStatus.EXPIRED);
                offer.setRespondedAt(now);

                updated = true;
            }
        }

        if (updated) {
            offerRepository.saveAllAndFlush(pendingOffers);
        }
    }

    // ==========================================
    // 4. ACCEPT OFFER
    // ==========================================

    @Override
    @Transactional
    public void acceptOffer(Long offerId, Long riderId) {

        // Step 1: Lock pickup first
        PickupRequest pickup =
                lockPickupRequestByOfferId(offerId);

        // Step 2: Lock rider second
        Rider rider = lockRider(riderId);

        // Step 3: Verify offer ownership
        RiderPickupOffer offer =
                getRiderOffer(offerId, rider);

        // Step 4: Validate offer
        validatePendingOffer(offer);

        // Step 5: Pickup must still be pending
        if (pickup.getStatus() != PickupRequestStatus.PENDING
                || pickup.getRider() != null) {

            throw new IllegalStateException(
                    "Pickup request is no longer available"
            );
        }

        // Step 6: Rider must still be eligible
        if (!isRiderEligible(rider, pickup)) {

            throw new IllegalStateException(
                    "Rider is unavailable or already busy"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        // ==========================================
        // ACCEPT RIDER OFFER
        // ==========================================

        offer.setStatus(RiderOfferStatus.ACCEPTED);
        offer.setRespondedAt(now);

        // ==========================================
        // ASSIGN RIDER TO PICKUP
        // ==========================================

        pickup.setRider(rider);
        pickup.setStatus(PickupRequestStatus.ACCEPTED);
        pickup.setAcceptedAt(now);

        // ==========================================
        // PHASE 6.4 - INITIALIZE JOURNEY
        // ==========================================

        pickup.setJourneyStatus(
                PickupJourneyStatus.RIDER_ASSIGNED
        );

        pickup.setJourneyUpdatedAt(now);

        // ==========================================
        // MARK RIDER BUSY
        // ==========================================

        rider.setStatus(RiderStatus.BUSY);

        // ==========================================
        // SAVE OFFER, PICKUP AND RIDER
        // ==========================================

        offerRepository.save(offer);

        pickupRequestRepository.save(pickup);

        riderRepository.save(rider);

        // ==========================================
        // PHASE 6.4 - SAVE JOURNEY HISTORY
        // ==========================================

        PickupJourneyHistory journeyHistory =
                PickupJourneyHistory.builder()
                        .pickupRequest(pickup)
                        .journeyStatus(
                                PickupJourneyStatus.RIDER_ASSIGNED
                        )
                        .updatedAt(now)
                        .remarks(
                                "Rider accepted pickup request"
                        )
                        .build();

        journeyHistoryRepository.save(journeyHistory);

        // ==========================================
        // CANCEL OTHER PENDING OFFERS
        // ==========================================

        List<RiderPickupOffer> pendingOffers =
                offerRepository.findByPickupRequestAndStatus(
                        pickup,
                        RiderOfferStatus.PENDING
                );

        for (RiderPickupOffer pending : pendingOffers) {

            if (!pending.getOfferId().equals(offerId)) {

                pending.setStatus(RiderOfferStatus.CANCELLED);
                pending.setRespondedAt(now);
            }
        }

        offerRepository.saveAll(pendingOffers);

        // ==========================================
        // PHASE 6.5 - PUBLISH JOURNEY NOTIFICATION
        // ==========================================

        JourneyStatusChangedEvent event =
                new JourneyStatusChangedEvent(
                        pickup.getPickupRequestId(),
                        pickup.getPatient().getUserId(),
                        pickup.getPatient().getEmail(),
                        PickupJourneyStatus.RIDER_ASSIGNED,
                        now,
                        "A rider has accepted your pickup request"
                );

        eventPublisher.publishEvent(event);

        log.info(
                "Rider acceptance notification event published: "
                        + "pickupId={}, patientId={}, riderId={}",
                pickup.getPickupRequestId(),
                pickup.getPatient().getUserId(),
                riderId
        );

        log.info(
                "Pickup {} accepted by rider {}. Journey initialized.",
                pickup.getPickupRequestId(),
                riderId
        );
    }

    // ==========================================
    // 5. REJECT OFFER
    // ==========================================

    @Override
    @Transactional
    public void rejectOffer(Long offerId, Long riderId) {

        PickupRequest pickup =
                lockPickupRequestByOfferId(offerId);

        Rider rider = lockRider(riderId);

        RiderPickupOffer offer =
                getRiderOffer(offerId, rider);

        validatePendingOffer(offer);

        if (pickup.getStatus() != PickupRequestStatus.PENDING
                || pickup.getRider() != null) {

            throw new IllegalStateException(
                    "Pickup request is no longer pending"
            );
        }

        offer.setStatus(RiderOfferStatus.REJECTED);
        offer.setRespondedAt(LocalDateTime.now());

        offerRepository.saveAndFlush(offer);

        log.info(
                "Offer {} rejected by rider {}",
                offerId,
                riderId
        );

        // Dispatch next eligible rider
        dispatchNextRider(pickup);
    }

    // ==========================================
    // 6. CHECK RIDER ELIGIBILITY
    // ==========================================

    private boolean isRiderEligible(
            Rider rider,
            PickupRequest pickup) {

        // Rider profile must be active
        if (!Boolean.TRUE.equals(rider.getActive())) {
            return false;
        }

        // Rider must be ONLINE
        if (rider.getStatus() != RiderStatus.ONLINE) {
            return false;
        }

        // Linked user account must be active
        if (rider.getUser() == null
                || !Boolean.TRUE.equals(
                        rider.getUser().getActive())) {

            return false;
        }

        // Rider area must be active
        if (rider.getArea() == null
                || !Boolean.TRUE.equals(
                        rider.getArea().getActive())) {

            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime cutoff =
                now.minusMinutes(LOCATION_VALID_MINUTES);

        // GPS location must be recent
        if (rider.getLastLocationUpdatedAt() == null
                || rider.getLastLocationUpdatedAt().isBefore(cutoff)
                || rider.getLastLocationUpdatedAt().isAfter(now)) {

            return false;
        }

        Double latitude = rider.getCurrentLatitude();
        Double longitude = rider.getCurrentLongitude();

        // Validate GPS coordinates
        if (latitude == null
                || longitude == null
                || !Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90
                || latitude > 90
                || longitude < -180
                || longitude > 180) {

            return false;
        }

        // Calculate distance
        double distanceKm = DistanceUtil.calculateDistance(
                pickup.getPickupLatitude(),
                pickup.getPickupLongitude(),
                latitude,
                longitude
        );

        if (!Double.isFinite(distanceKm)
                || distanceKm > MAX_DISTANCE_KM) {

            return false;
        }

        // Prevent multiple active pickups
        return !pickupRequestRepository
                .existsByRiderRiderIdAndStatus(
                        rider.getRiderId(),
                        PickupRequestStatus.ACCEPTED
                );
    }

    // ==========================================
    // 7. VALIDATE PENDING OFFER
    // ==========================================

    private void validatePendingOffer(RiderPickupOffer offer) {

        if (offer.getStatus() != RiderOfferStatus.PENDING) {

            throw new IllegalStateException(
                    "Offer is no longer pending"
            );
        }

        if (offer.getExpiresAt() == null
                || !offer.getExpiresAt()
                        .isAfter(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Pickup offer has expired"
            );
        }
    }

    // ==========================================
    // 8. LOCK PICKUP REQUEST
    // ==========================================

    private PickupRequest lockPickupRequest(
            Long pickupRequestId) {

        return pickupRequestRepository
                .lockByPickupRequestId(pickupRequestId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup request not found"
                        )
                );
    }

    // ==========================================
    // 9. LOCK PICKUP USING OFFER ID
    // ==========================================

    private PickupRequest lockPickupRequestByOfferId(
            Long offerId) {

        Long pickupRequestId = offerRepository
                .findPickupRequestIdByOfferId(offerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup offer not found"
                        )
                );

        return lockPickupRequest(pickupRequestId);
    }

    // ==========================================
    // 10. LOCK RIDER
    // ==========================================

    private Rider lockRider(Long riderId) {

        return riderRepository
                .lockByRiderId(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"
                        )
                );
    }

    // ==========================================
    // 11. GET RIDER OFFER
    // ==========================================

    private RiderPickupOffer getRiderOffer(
            Long offerId,
            Rider rider) {

        return offerRepository
                .findByOfferIdAndRider(
                        offerId,
                        rider
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup offer not found for this rider"
                        )
                );
    }

    // ==========================================
    // 12. GET PENDING OFFERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<RiderPickupOfferResponseDto> getPendingOffers(
            Long riderId) {

        Rider rider = riderRepository
                .findById(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found"
                        )
                );

        return offerRepository
                .findByRiderAndStatusAndExpiresAtAfter(
                        rider,
                        RiderOfferStatus.PENDING,
                        LocalDateTime.now()
                )
                .stream()

                // Only offers for pending pickups
                .filter(offer ->
                        offer.getPickupRequest().getStatus()
                                == PickupRequestStatus.PENDING
                )

                .map(offer ->
                        RiderPickupOfferResponseDto.builder()
                                .offerId(
                                        offer.getOfferId()
                                )
                                .patientName(
                                        offer.getPickupRequest()
                                                .getPatient()
                                                .getName()
                                )
                                .distanceKm(
                                        offer.getDistanceKm()
          
                                		)
                                .status(
                                        offer.getStatus()
                                )
                                .offeredAt(
                                        offer.getOfferedAt()
                                )
                                .expiresAt(
                                        offer.getExpiresAt()
                                )
                                .build()
                )
                .toList();
    }
}