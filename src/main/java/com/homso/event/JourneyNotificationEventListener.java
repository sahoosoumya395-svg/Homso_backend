package com.homso.event;

import org.springframework.stereotype.Component;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.homso.service.JourneyNotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class JourneyNotificationEventListener {

    private final JourneyNotificationService notificationService;

    // ==========================================
    // SEND ONLY AFTER SUCCESSFUL COMMIT
    // ==========================================

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onJourneyStatusChanged(
            JourneyStatusChangedEvent event) {

        try {

            notificationService.sendJourneyNotification(event);

        } catch (Exception ex) {

            log.error(
                    "Failed to deliver journey notification for pickup {}",
                    event.pickupRequestId(),
                    ex
            );
        }
    }
}