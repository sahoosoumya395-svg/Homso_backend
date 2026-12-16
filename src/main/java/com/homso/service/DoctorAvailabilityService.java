
package com.homso.service;

import com.homso.dto.DoctorAvailabilityRequestDto;
import com.homso.dto.DoctorAvailabilityResponseDto;

import java.util.List;

public interface DoctorAvailabilityService {

    // Add doctor availability
    DoctorAvailabilityResponseDto addAvailability(
            DoctorAvailabilityRequestDto request);

    // Get all availability records for a doctor
    List<DoctorAvailabilityResponseDto> getByDoctorId(
            Long doctorId);

    // Get active availability records
    List<DoctorAvailabilityResponseDto> getActiveByDoctorId(
            Long doctorId);

    // Get availability by ID
    DoctorAvailabilityResponseDto getById(
            Long availabilityId);

    // Update availability
    DoctorAvailabilityResponseDto updateAvailability(
            Long availabilityId,
            DoctorAvailabilityRequestDto request);

    // Deactivate availability
    void deactivateAvailability(Long availabilityId);
}
