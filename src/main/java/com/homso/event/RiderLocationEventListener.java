package com.homso.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.homso.service.RiderLocationNotificationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RiderLocationEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(
                    RiderLocationEventListener.class
            );

    private final RiderLocationNotificationService notificationService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleLocationUpdate(
            RiderLocationUpdatedEvent event) {

        try {

            notificationService.sendLocationNotification(event);

        } catch (Exception exception) {

            log.error(
                    "Failed to deliver rider location notification. Rider ID: {}",
                    event.riderId(),
                    exception
            );
        }
    }
}