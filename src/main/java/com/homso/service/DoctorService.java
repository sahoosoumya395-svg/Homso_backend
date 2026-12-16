
package com.homso.service;

import com.homso.dto.DoctorRequestDto;
import com.homso.dto.DoctorResponseDto;

import java.util.List;

public interface DoctorService {

    DoctorResponseDto registerDoctor(
            DoctorRequestDto request);

    DoctorResponseDto getDoctorById(Long doctorId);

    List<DoctorResponseDto> getAllDoctors();

    List<DoctorResponseDto> getActiveDoctors();

    List<DoctorResponseDto> getDoctorsByArea(Long areaId);

    List<DoctorResponseDto> getDoctorsBySpecialization(
            String specialization);

    DoctorResponseDto updateDoctor(
            Long doctorId,
            DoctorRequestDto request);

    void deactivateDoctor(Long doctorId);
}
