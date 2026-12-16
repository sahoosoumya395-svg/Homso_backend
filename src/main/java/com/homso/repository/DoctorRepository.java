
package com.homso.repository;

import com.homso.entity.Doctor;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository
        extends JpaRepository<Doctor, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByMobileNumber(String mobileNumber);

    boolean existsByMedicalRegistrationNumber(
            String medicalRegistrationNumber);

    Optional<Doctor> findByEmailIgnoreCase(String email);

    List<Doctor> findByAreaAreaIdAndActiveTrue(Long areaId);

    List<Doctor> findBySpecializationIgnoreCaseAndActiveTrue(
            String specialization);

    List<Doctor> findByActiveTrue();

    // Lock doctor during availability creation/update
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT d FROM Doctor d
        WHERE d.doctorId = :doctorId
    """)
    Optional<Doctor> lockByDoctorId(
            @Param("doctorId") Long doctorId);
}
