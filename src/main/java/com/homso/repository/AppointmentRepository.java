package com.homso.repository;

import com.homso.entity.Appointment;
import com.homso.enums.AppointmentStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // ==========================================
    // EXISTING METHODS
    // ==========================================

    List<Appointment> findByPatientUserId(Long patientId);

    List<Appointment> findByDoctorDoctorId(Long doctorId);

    List<Appointment> findByDoctorDoctorIdAndAppointmentDate(
            Long doctorId,
            LocalDate appointmentDate);

    List<Appointment> findByStatus(
            AppointmentStatus status);

    List<Appointment> findByPatientUserIdAndAppointmentDate(
            Long patientId,
            LocalDate appointmentDate);

    boolean existsByDoctorDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status);

    Optional<Appointment>
            findByDoctorDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
                    Long doctorId,
                    LocalDate appointmentDate,
                    LocalTime appointmentTime,
                    AppointmentStatus status);

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.doctor.doctorId = :doctorId
        AND a.appointmentDate = :date
        AND a.status = :status
        AND a.appointmentTime >= :startTime
        AND a.appointmentTime < :endTime
    """)
    List<Appointment> findAppointmentsInTimeRange(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("status") AppointmentStatus status);

    long countByAppointmentDate(LocalDate appointmentDate);

    // ==========================================
    // NEW ADMIN METHODS
    // ==========================================

    // Filter appointments by status
    Page<Appointment> findByStatus(
            AppointmentStatus status,
            Pageable pageable);

    // Filter appointments by date
    Page<Appointment> findByAppointmentDate(
            LocalDate appointmentDate,
            Pageable pageable);

    // Search by patient name, email, mobile or reason
    @Query(
        value = """
            SELECT a FROM Appointment a
            JOIN a.patient p
            WHERE
                LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(p.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR p.mobileNumber LIKE CONCAT('%', :keyword, '%')
                OR LOWER(a.reason) LIKE LOWER(CONCAT('%', :keyword, '%'))
            """,
        countQuery = """
            SELECT COUNT(a) FROM Appointment a
            JOIN a.patient p
            WHERE
                LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(p.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR p.mobileNumber LIKE CONCAT('%', :keyword, '%')
                OR LOWER(a.reason) LIKE LOWER(CONCAT('%', :keyword, '%'))
            """
    )
    Page<Appointment> searchAppointments(
            @Param("keyword") String keyword,
            Pageable pageable);
    
 // ==========================================
 // ADMIN REPORT METHODS
 // ==========================================

 List<Appointment> findByAppointmentDateBetween(
         LocalDate fromDate,
         LocalDate toDate);
    
    
    
    
    
}