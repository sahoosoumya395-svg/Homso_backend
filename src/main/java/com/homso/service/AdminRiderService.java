package com.homso.service;

import com.homso.dto.AdminRiderResponseDto;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminRiderService {

    Page<AdminRiderResponseDto> getAllRiders(
            Pageable pageable);

    AdminRiderResponseDto getRiderById(
            Long riderId);

    Page<AdminRiderResponseDto> searchRiders(
            String keyword,
            Pageable pageable);

    AdminRiderResponseDto activateRider(
            Long riderId);

    AdminRiderResponseDto deactivateRider(
            Long riderId);
}