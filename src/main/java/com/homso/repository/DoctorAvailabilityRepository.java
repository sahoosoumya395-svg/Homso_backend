
package com.homso.repository;

import com.homso.entity.Doctor;
import com.homso.entity.DoctorAvailability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


@Repository
public interface DoctorAvailabilityRepository
        extends JpaRepository<DoctorAvailability, Long> {

	


@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT d FROM Doctor d WHERE d.doctorId = :doctorId")
Optional<Doctor> lockByDoctorId(
        @Param("doctorId") Long doctorId);


    // Get all schedules for a doctor
    List<DoctorAvailability> findByDoctorDoctorId(
            Long doctorId);

    // Get active schedules for a doctor
    List<DoctorAvailability> findByDoctorDoctorIdAndActiveTrue(
            Long doctorId);

    // Get active schedules for a specific date
    List<DoctorAvailability>
            findByDoctorDoctorIdAndAvailableDateAndActiveTrue(
                    Long doctorId,
                    LocalDate availableDate);

    // Find an active schedule covering a specific time
    @Query("""
        SELECT da FROM DoctorAvailability da
        WHERE da.doctor.doctorId = :doctorId
        AND da.availableDate = :date
        AND da.active = true
        AND da.startTime <= :time
        AND da.endTime > :time
    """)
    List<DoctorAvailability> findAvailableAtTime(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            @Param("time") LocalTime time);

    // Check overlapping active schedules
    @Query("""
        SELECT CASE WHEN COUNT(da) > 0
            THEN true ELSE false END
        FROM DoctorAvailability da
        WHERE da.doctor.doctorId = :doctorId
        AND da.availableDate = :date
        AND da.active = true
        AND da.startTime < :endTime
        AND da.endTime > :startTime
        AND (:excludeId IS NULL
             OR da.availabilityId <> :excludeId)
    """)
    boolean existsOverlappingAvailability(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId);

    // Find a specific schedule for a doctor
    Optional<DoctorAvailability>
            findByAvailabilityIdAndDoctorDoctorId(
                    Long availabilityId,
                    Long doctorId);
}
