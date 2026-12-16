package com.homso.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.homso.entity.PickupRequest;
import com.homso.entity.RiderPickupOffer;

import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderOfferStatus;

import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderPickupOfferRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RiderOfferExpirationService {

    private final RiderPickupOfferRepository offerRepository;

    private final PickupRequestRepository pickupRequestRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void expireOneOffer(Long offerId) {

        // Step 1: Find pickup ID
        Long pickupId = offerRepository
                .findPickupRequestIdByOfferId(offerId)
                .orElse(null);

        if (pickupId == null) {
            return;
        }

        // Step 2: Lock pickup request
        PickupRequest pickup = pickupRequestRepository
                .lockByPickupRequestId(pickupId)
                .orElse(null);

        if (pickup == null) {
            return;
        }

        // Step 3: Find offer
        RiderPickupOffer offer = offerRepository
                .findById(offerId)
                .orElse(null);

        if (offer == null
                || offer.getStatus() != RiderOfferStatus.PENDING) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // Step 4: Check expiration
        if (offer.getExpiresAt() == null
                || offer.getExpiresAt().isAfter(now)) {
            return;
        }

        // Step 5: Check pickup status
        if (pickup.getStatus() != PickupRequestStatus.PENDING
                || pickup.getRider() != null) {

            // Pickup is no longer available
            offer.setStatus(RiderOfferStatus.CANCELLED);
            offer.setRespondedAt(now);

            offerRepository.saveAndFlush(offer);
            return;
        }

        // Step 6: Expire offer
        offer.setStatus(RiderOfferStatus.EXPIRED);
        offer.setRespondedAt(now);

        offerRepository.saveAndFlush(offer);
    }
}