package com.homso.service;

import com.homso.event.RiderLocationUpdatedEvent;

public interface RiderLocationNotificationService {

    void sendLocationNotification(
            RiderLocationUpdatedEvent event
    );
}