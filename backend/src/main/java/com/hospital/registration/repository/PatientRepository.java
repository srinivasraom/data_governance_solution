package com.hospital.registration.repository;

import com.hospital.registration.model.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientRepository extends JpaRepository<Patient, UUID> {

    Optional<Patient> findByPatientId(String patientId);

    boolean existsByPatientId(String patientId);

    @Query("SELECT p FROM Patient p WHERE " +
           "LOWER(p.fullName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.patientId) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "p.phone LIKE CONCAT('%', :query, '%')")
    Page<Patient> searchPatients(@Param("query") String query, Pageable pageable);

    @Query("SELECT p FROM Patient p WHERE " +
           "LOWER(p.fullName) = LOWER(:fullName) AND " +
           "p.dateOfBirth = :dateOfBirth")
    List<Patient> findPotentialDuplicates(
            @Param("fullName") String fullName,
            @Param("dateOfBirth") LocalDate dateOfBirth);

    @Query("SELECT p FROM Patient p WHERE " +
           "LOWER(p.fullName) LIKE LOWER(CONCAT('%', :name, '%')) AND " +
           "p.dateOfBirth = :dob")
    List<Patient> findByNameAndDob(
            @Param("name") String name,
            @Param("dob") LocalDate dob);

    Page<Patient> findByFullNameContainingIgnoreCase(String name, Pageable pageable);

    Page<Patient> findByPhoneContaining(String phone, Pageable pageable);

    @Query("SELECT COUNT(p) FROM Patient p WHERE p.createdAt >= :since")
    long countRecentPatients(@Param("since") java.time.LocalDateTime since);
}
