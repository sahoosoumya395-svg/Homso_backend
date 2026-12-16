
package com.homso.service.impl;

import com.homso.dto.DoctorRequestDto;
import com.homso.dto.DoctorResponseDto;
import com.homso.entity.Area;
import com.homso.entity.Doctor;
import com.homso.repository.AreaRepository;
import com.homso.repository.DoctorRepository;
import com.homso.service.DoctorService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final AreaRepository areaRepository;

    @Override
    @Transactional
    public DoctorResponseDto registerDoctor(
            DoctorRequestDto request) {

        String email = request.getEmail().trim();
        String mobile = request.getMobileNumber().trim();
        String registrationNumber =
                request.getMedicalRegistrationNumber().trim();

        validateUniqueFields(email, mobile, registrationNumber);

        Area area = findActiveArea(request.getAreaId());

        Doctor doctor = Doctor.builder()
                .doctorName(request.getDoctorName().trim())
                .email(email)
                .mobileNumber(mobile)
                .specialization(request.getSpecialization().trim())
                .qualification(request.getQualification().trim())
                .experienceYears(request.getExperienceYears())
                .medicalRegistrationNumber(registrationNumber)
                .area(area)
                .active(true)
                .build();

        return mapToResponse(doctorRepository.save(doctor));
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponseDto getDoctorById(Long doctorId) {
        return mapToResponse(findDoctor(doctorId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponseDto> getAllDoctors() {
        return doctorRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponseDto> getActiveDoctors() {
        return doctorRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponseDto> getDoctorsByArea(Long areaId) {
        return doctorRepository
                .findByAreaAreaIdAndActiveTrue(areaId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponseDto> getDoctorsBySpecialization(
            String specialization) {

        return doctorRepository
                .findBySpecializationIgnoreCaseAndActiveTrue(
                        specialization.trim())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public DoctorResponseDto updateDoctor(
            Long doctorId,
            DoctorRequestDto request) {

        Doctor doctor = findDoctor(doctorId);

        String email = request.getEmail().trim();
        String mobile = request.getMobileNumber().trim();
        String registrationNumber =
                request.getMedicalRegistrationNumber().trim();

        if (!doctor.getEmail().equalsIgnoreCase(email)
                && doctorRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Doctor email already exists");
        }

        if (!doctor.getMobileNumber().equals(mobile)
                && doctorRepository.existsByMobileNumber(mobile)) {
            throw new IllegalArgumentException(
                    "Doctor mobile number already exists");
        }

        if (!doctor.getMedicalRegistrationNumber()
                .equals(registrationNumber)
                && doctorRepository
                    .existsByMedicalRegistrationNumber(registrationNumber)) {
            throw new IllegalArgumentException(
                    "Medical registration number already exists");
        }

        Area area = findActiveArea(request.getAreaId());

        doctor.setDoctorName(request.getDoctorName().trim());
        doctor.setEmail(email);
        doctor.setMobileNumber(mobile);
        doctor.setSpecialization(request.getSpecialization().trim());
        doctor.setQualification(request.getQualification().trim());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setMedicalRegistrationNumber(registrationNumber);
        doctor.setArea(area);

        return mapToResponse(doctorRepository.save(doctor));
    }

    @Override
    @Transactional
    public void deactivateDoctor(Long doctorId) {

        Doctor doctor = findDoctor(doctorId);
        doctor.setActive(false);

        doctorRepository.save(doctor);
    }

    private Doctor findDoctor(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Doctor not found with ID: " + doctorId));
    }

    private Area findActiveArea(Long areaId) {

        Area area = areaRepository.findById(areaId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Area not found with ID: " + areaId));

        if (!Boolean.TRUE.equals(area.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign doctor to inactive area");
        }

        return area;
    }

    private void validateUniqueFields(
            String email,
            String mobile,
            String registrationNumber) {

        if (doctorRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Doctor email already exists");
        }

        if (doctorRepository.existsByMobileNumber(mobile)) {
            throw new IllegalArgumentException(
                    "Doctor mobile number already exists");
        }

        if (doctorRepository
                .existsByMedicalRegistrationNumber(registrationNumber)) {
            throw new IllegalArgumentException(
                    "Medical registration number already exists");
        }
    }

    private DoctorResponseDto mapToResponse(Doctor doctor) {

        return DoctorResponseDto.builder()
                .doctorId(doctor.getDoctorId())
                .doctorName(doctor.getDoctorName())
                .email(doctor.getEmail())
                .mobileNumber(doctor.getMobileNumber())
                .specialization(doctor.getSpecialization())
                .qualification(doctor.getQualification())
                .experienceYears(doctor.getExperienceYears())
                .medicalRegistrationNumber(
                        doctor.getMedicalRegistrationNumber())
                .areaId(doctor.getArea().getAreaId())
                .areaName(doctor.getArea().getAreaName())
                .city(doctor.getArea().getCity())
                .active(doctor.getActive())
                .build();
    }
}
