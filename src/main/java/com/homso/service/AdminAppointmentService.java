package com.homso.service;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.homso.dto.AdminAppointmentResponseDto;
import com.homso.enums.AppointmentStatus;

public interface AdminAppointmentService {

    Page<AdminAppointmentResponseDto> getAllAppointments(
            Pageable pageable);

    AdminAppointmentResponseDto getAppointmentById(
            Long appointmentId);

    Page<AdminAppointmentResponseDto> searchAppointments(
            String keyword,
            Pageable pageable);

    Page<AdminAppointmentResponseDto> getAppointmentsByStatus(
            AppointmentStatus status,
            Pageable pageable);

    Page<AdminAppointmentResponseDto> getAppointmentsByDate(
            LocalDate date,
            Pageable pageable);
}