package com.homso.service.impl;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.AdminAppointmentResponseDto;
import com.homso.entity.Appointment;
import com.homso.enums.AppointmentStatus;
import com.homso.repository.AppointmentRepository;
import com.homso.service.AdminAppointmentService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminAppointmentServiceImpl
        implements AdminAppointmentService {

    private final AppointmentRepository appointmentRepository;

    // ==========================================
    // 1. GET ALL APPOINTMENTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAppointmentResponseDto> getAllAppointments(
            Pageable pageable) {

        return appointmentRepository
                .findAll(pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 2. GET APPOINTMENT BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminAppointmentResponseDto getAppointmentById(
            Long appointmentId) {

        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Appointment not found with ID: "
                                        + appointmentId));

        return mapToResponse(appointment);
    }

    // ==========================================
    // 3. SEARCH APPOINTMENTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAppointmentResponseDto> searchAppointments(
            String keyword,
            Pageable pageable) {

        if (keyword == null || keyword.isBlank()) {
            return getAllAppointments(pageable);
        }

        return appointmentRepository
                .searchAppointments(keyword.trim(), pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 4. FILTER BY STATUS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAppointmentResponseDto> getAppointmentsByStatus(
            AppointmentStatus status,
            Pageable pageable) {

        return appointmentRepository
                .findByStatus(status, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 5. FILTER BY DATE
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAppointmentResponseDto> getAppointmentsByDate(
            LocalDate date,
            Pageable pageable) {

        return appointmentRepository
                .findByAppointmentDate(date, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 6. ENTITY TO DTO
    // ==========================================

    private AdminAppointmentResponseDto mapToResponse(
            Appointment appointment) {

        return AdminAppointmentResponseDto.builder()

                .appointmentId(
                        appointment.getAppointmentId())

                .patientId(
                        appointment.getPatient().getUserId())

                .patientName(
                        appointment.getPatient().getName())

                .patientEmail(
                        appointment.getPatient().getEmail())

                .patientMobileNumber(
                        appointment.getPatient().getMobileNumber())

                .doctorId(
                        appointment.getDoctor().getDoctorId())

                .appointmentDate(
                        appointment.getAppointmentDate())

                .appointmentTime(
                        appointment.getAppointmentTime())

                .reason(
                        appointment.getReason())

                .status(
                        appointment.getStatus())

                .createdAt(
                        appointment.getCreatedAt())

                .updatedAt(
                        appointment.getUpdatedAt())

                .build();
    }
}