
package com.homso.service;

import com.homso.dto.AppointmentRequestDto;
import com.homso.dto.AppointmentResponseDto;

import java.util.List;

public interface AppointmentService {

    AppointmentResponseDto bookAppointment(
            AppointmentRequestDto request);

    AppointmentResponseDto getAppointmentById(
            Long appointmentId);

    List<AppointmentResponseDto> getAllAppointments();

    List<AppointmentResponseDto> getAppointmentsByPatient(
            Long patientId);

    List<AppointmentResponseDto> getAppointmentsByDoctor(
            Long doctorId);

    AppointmentResponseDto cancelAppointment(
            Long appointmentId);

    AppointmentResponseDto completeAppointment(
            Long appointmentId);
}
