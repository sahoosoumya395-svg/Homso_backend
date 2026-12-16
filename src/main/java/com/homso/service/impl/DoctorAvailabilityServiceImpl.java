
package com.homso.service.impl;

import com.homso.dto.DoctorAvailabilityRequestDto;
import com.homso.dto.DoctorAvailabilityResponseDto;
import com.homso.entity.Doctor;
import com.homso.entity.DoctorAvailability;
import com.homso.repository.DoctorAvailabilityRepository;
import com.homso.repository.DoctorRepository;
import com.homso.service.DoctorAvailabilityService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorAvailabilityServiceImpl
        implements DoctorAvailabilityService {

    private final DoctorAvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;

    // Add availability
    @Override
    @Transactional
    public DoctorAvailabilityResponseDto addAvailability(
            DoctorAvailabilityRequestDto request) {

        Doctor doctor = findActiveDoctor(request.getDoctorId());

        validateSchedule(
                request.getAvailableDate(),
                request.getStartTime(),
                request.getEndTime());

        // Lock the doctor row to serialize schedule changes.
        doctorRepository.lockByDoctorId(doctor.getDoctorId());

        checkOverlap(
                doctor.getDoctorId(),
                request.getAvailableDate(),
                request.getStartTime(),
                request.getEndTime(),
                null);

        DoctorAvailability availability =
                DoctorAvailability.builder()
                        .doctor(doctor)
                        .availableDate(request.getAvailableDate())
                        .startTime(request.getStartTime())
                        .endTime(request.getEndTime())
                        .active(true)
                        .build();

        return mapToResponse(
                availabilityRepository.save(availability));
    }

    // Get all schedules for a doctor
    @Override
    @Transactional(readOnly = true)
    public List<DoctorAvailabilityResponseDto> getByDoctorId(
            Long doctorId) {

        return availabilityRepository
                .findByDoctorDoctorId(doctorId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get active schedules for a doctor
    @Override
    @Transactional(readOnly = true)
    public List<DoctorAvailabilityResponseDto> getActiveByDoctorId(
            Long doctorId) {

        return availabilityRepository
                .findByDoctorDoctorIdAndActiveTrue(doctorId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get availability by ID
    @Override
    @Transactional(readOnly = true)
    public DoctorAvailabilityResponseDto getById(
            Long availabilityId) {

        return mapToResponse(findAvailability(availabilityId));
    }

    // Update availability
    @Override
    @Transactional
    public DoctorAvailabilityResponseDto updateAvailability(
            Long availabilityId,
            DoctorAvailabilityRequestDto request) {

        DoctorAvailability availability =
                findAvailability(availabilityId);

        Doctor doctor = findActiveDoctor(request.getDoctorId());

        validateSchedule(
                request.getAvailableDate(),
                request.getStartTime(),
                request.getEndTime());

        // Lock both doctors in a consistent order if reassigned.
        Long oldDoctorId = availability.getDoctor().getDoctorId();
        Long newDoctorId = doctor.getDoctorId();

        if (oldDoctorId.equals(newDoctorId)) {
            doctorRepository.lockByDoctorId(newDoctorId);
        } else {
            doctorRepository.lockByDoctorId(
                    Math.min(oldDoctorId, newDoctorId));
            doctorRepository.lockByDoctorId(
                    Math.max(oldDoctorId, newDoctorId));
        }

        checkOverlap(
                newDoctorId,
                request.getAvailableDate(),
                request.getStartTime(),
                request.getEndTime(),
                availabilityId);

        availability.setDoctor(doctor);
        availability.setAvailableDate(request.getAvailableDate());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());

        return mapToResponse(
                availabilityRepository.save(availability));
    }

    // Deactivate availability
    @Override
    @Transactional
    public void deactivateAvailability(Long availabilityId) {

        DoctorAvailability availability =
                findAvailability(availabilityId);

        availability.setActive(false);

        availabilityRepository.save(availability);
    }

    // Find an active doctor
    private Doctor findActiveDoctor(Long doctorId) {

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Doctor not found with ID: " + doctorId));

        if (!Boolean.TRUE.equals(doctor.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot manage availability for inactive doctor");
        }

        return doctor;
    }

    // Find availability by ID
    private DoctorAvailability findAvailability(Long availabilityId) {

        return availabilityRepository.findById(availabilityId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Availability not found with ID: "
                                        + availabilityId));
    }

    // Validate date and time
    private void validateSchedule(
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime) {

        if (date == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Date, start time and end time are required");
        }

        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Availability date cannot be in the past");
        }

        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }

        if (date.equals(LocalDate.now())
                && !endTime.isAfter(LocalTime.now())) {
            throw new IllegalArgumentException(
                    "Availability must end in the future");
        }
    }

    // Prevent overlapping schedules
    private void checkOverlap(
            Long doctorId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeId) {

        boolean overlapping =
                availabilityRepository.existsOverlappingAvailability(
                        doctorId,
                        date,
                        startTime,
                        endTime,
                        excludeId);

        if (overlapping) {
            throw new IllegalArgumentException(
                    "Doctor already has overlapping availability");
        }
    }

    // Convert entity to response DTO
    private DoctorAvailabilityResponseDto mapToResponse(
            DoctorAvailability availability) {

        Doctor doctor = availability.getDoctor();

        return DoctorAvailabilityResponseDto.builder()
                .availabilityId(availability.getAvailabilityId())
                .doctorId(doctor.getDoctorId())
                .doctorName(doctor.getDoctorName())
                .specialization(doctor.getSpecialization())
                .availableDate(availability.getAvailableDate())
                .startTime(availability.getStartTime())
                .endTime(availability.getEndTime())
                .active(availability.getActive())
                .build();
    }
}
