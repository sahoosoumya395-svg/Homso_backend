package com.homso.event;

import com.homso.service.RiderPickupOfferService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class PickupRequestEventListener {

    private final RiderPickupOfferService offerService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT)
    public void handlePickupRequestCreated(
            PickupRequestCreatedEvent event) {

        try {

            offerService.dispatchOffer(
                    event.pickupRequestId());

            log.info(
                "Dispatch processed for pickup request {}",
                event.pickupRequestId()
            );

        } catch (Exception e) {

            log.error(
                "Dispatch failed for pickup request {}",
                event.pickupRequestId(),
                e
            );
        }
    }
}