package com.hospital.registration.repository;

import com.hospital.registration.model.Visit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VisitRepository extends JpaRepository<Visit, String> {

    Optional<Visit> findByVisitId(String visitId);

    @Query("SELECT v FROM Visit v WHERE v.patient.id = :patientId ORDER BY v.visitDate DESC")
    Page<Visit> findByPatientId(@Param("patientId") UUID patientId, Pageable pageable);

    @Query("SELECT v FROM Visit v WHERE v.patient.id = :patientId ORDER BY v.visitDate DESC")
    List<Visit> findAllByPatientId(@Param("patientId") UUID patientId);

    @Query("SELECT v FROM Visit v WHERE v.doctor.id = :doctorId ORDER BY v.visitDate DESC")
    Page<Visit> findByDoctorId(@Param("doctorId") UUID doctorId, Pageable pageable);

    @Query("SELECT v FROM Visit v WHERE v.visitDate BETWEEN :startDate AND :endDate ORDER BY v.visitDate DESC")
    Page<Visit> findByDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );

    @Query("SELECT v FROM Visit v WHERE v.isEmergency = true ORDER BY v.visitDate DESC")
    Page<Visit> findEmergencyVisits(Pageable pageable);

    @Query("SELECT v FROM Visit v ORDER BY v.visitDate DESC")
    Page<Visit> findAllOrderByVisitDateDesc(Pageable pageable);

    @Query("SELECT COUNT(v) FROM Visit v WHERE v.visitDate >= :since")
    long countVisitsSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(v) FROM Visit v WHERE v.isEmergency = true AND v.visitDate >= :since")
    long countEmergencyVisitsSince(@Param("since") LocalDateTime since);
}
