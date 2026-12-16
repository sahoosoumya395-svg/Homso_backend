package com.homso.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.homso.dto.AdminPickupResponseDto;
import com.homso.enums.PickupRequestStatus;

public interface AdminPickupService {

    Page<AdminPickupResponseDto> getAllPickups(
            Pageable pageable);

    AdminPickupResponseDto getPickupById(
            Long pickupId);

    Page<AdminPickupResponseDto> searchPickups(
            String keyword,
            Pageable pageable);

    Page<AdminPickupResponseDto> getPickupsByStatus(
            PickupRequestStatus status,
            Pageable pageable);

    Page<AdminPickupResponseDto> getPickupsByRider(
            Long riderId,
            Pageable pageable);

    Page<AdminPickupResponseDto> getPickupsByPatient(
            Long patientId,
            Pageable pageable);
}