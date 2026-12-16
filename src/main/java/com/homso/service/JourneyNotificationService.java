package com.homso.service;

import com.homso.dto.JourneyNotificationDto;
import com.homso.event.JourneyStatusChangedEvent;

public interface JourneyNotificationService {

    // ==========================================
    // 1. EXISTING NOTIFICATION METHOD
    // ==========================================

    void notifyPatient(
            Long patientId,
            JourneyNotificationDto notification
    );

    // ==========================================
    // 2. PHASE 6.5.5 - EVENT NOTIFICATION
    // ==========================================

    void sendJourneyNotification(
            JourneyStatusChangedEvent event
    );
}