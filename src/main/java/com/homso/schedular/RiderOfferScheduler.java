package com.homso.schedular;

import com.homso.service.impl.RiderOfferExpirationCoordinator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RiderOfferScheduler {

    private final RiderOfferExpirationCoordinator coordinator;

    @Scheduled(fixedDelay = 5000)
    public void processExpiredOffers() {

        try {

            coordinator.processExpiredOffers();

        } catch (Exception e) {

            log.error(
                    "Error processing expired rider offers",
                    e
            );
        }
    }
}