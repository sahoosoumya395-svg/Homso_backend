package com.homso.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.homso.enums.RiderOfferStatus;
import com.homso.repository.RiderPickupOfferRepository;
import com.homso.service.RiderPickupOfferService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiderOfferExpirationCoordinator {

    private final RiderPickupOfferRepository offerRepository;

    private final RiderOfferExpirationService expirationService;

    private final RiderPickupOfferService offerService;

    public void processExpiredOffers() {

        List<Long> expiredOfferIds =
                offerRepository.findExpiredOfferIds(
                        RiderOfferStatus.PENDING,
                        LocalDateTime.now()
                );

        for (Long offerId : expiredOfferIds) {

            try {

                Long pickupId = offerRepository
                        .findPickupRequestIdByOfferId(offerId)
                        .orElse(null);

                if (pickupId == null) {
                    continue;
                }

                expirationService.expireOneOffer(offerId);

                // Call through Spring proxy
                offerService.dispatchOffer(pickupId);

            } catch (Exception e) {

                log.error(
                        "Failed to process expired offer {}",
                        offerId,
                        e
                );
            }
        }
    }
}