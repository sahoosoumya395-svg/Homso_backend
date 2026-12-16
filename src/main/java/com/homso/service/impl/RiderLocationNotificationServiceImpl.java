package com.homso.service.impl;

import java.util.List;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.RiderLocationNotificationDto;
import com.homso.entity.PickupRequest;
import com.homso.enums.PickupRequestStatus;
import com.homso.event.RiderLocationUpdatedEvent;
import com.homso.repository.PickupRequestRepository;
import com.homso.service.RiderLocationNotificationService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RiderLocationNotificationServiceImpl
        implements RiderLocationNotificationService {

    private final PickupRequestRepository pickupRequestRepository;

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional(readOnly = true)
    public void sendLocationNotification(
            RiderLocationUpdatedEvent event) {

        List<PickupRequest> activePickups =
                pickupRequestRepository
                        .findByRiderRiderIdAndStatus(
                                event.riderId(),
                                PickupRequestStatus.ACCEPTED
                        );

        for (PickupRequest pickup : activePickups) {

            String patientEmail =
                    pickup.getPatient().getEmail();

            if (patientEmail == null
                    || patientEmail.isBlank()) {
                continue;
            }

            RiderLocationNotificationDto notification =
                    RiderLocationNotificationDto.builder()
                            .pickupRequestId(
                                    pickup.getPickupRequestId())
                            .riderId(event.riderId())
                            .latitude(event.latitude())
                            .longitude(event.longitude())
                            .updatedAt(event.updatedAt())
                            .build();

            messagingTemplate.convertAndSendToUser(
                    patientEmail,
                    "/queue/rider-location",
                    notification
            );
        }
    }
}