package com.hospital.registration.repository;

import com.hospital.registration.model.PolicyDecisionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface PolicyDecisionLogRepository extends JpaRepository<PolicyDecisionLog, UUID> {

    Page<PolicyDecisionLog> findByUserIdOrderByTimestampDesc(UUID userId, Pageable pageable);

    @Query("SELECT p FROM PolicyDecisionLog p WHERE p.decision = false ORDER BY p.timestamp DESC")
    Page<PolicyDecisionLog> findViolations(Pageable pageable);

    @Query("SELECT p FROM PolicyDecisionLog p WHERE p.decision = false AND p.timestamp >= :since ORDER BY p.timestamp DESC")
    List<PolicyDecisionLog> findViolationsSince(@Param("since") LocalDateTime since);

    @Query("SELECT p FROM PolicyDecisionLog p WHERE p.datasetId = :datasetId AND p.timestamp >= :since ORDER BY p.timestamp DESC")
    List<PolicyDecisionLog> findByDatasetIdSince(@Param("datasetId") String datasetId, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(p) FROM PolicyDecisionLog p WHERE p.decision = false AND p.timestamp >= :since")
    long countViolationsSince(@Param("since") LocalDateTime since);

    @Query("SELECT p FROM PolicyDecisionLog p WHERE p.timestamp BETWEEN :startDate AND :endDate ORDER BY p.timestamp DESC")
    List<PolicyDecisionLog> findByTimestampBetween(@Param("startDate") LocalDateTime startDate,
                                                   @Param("endDate") LocalDateTime endDate);

    Page<PolicyDecisionLog> findAllByOrderByTimestampDesc(Pageable pageable);
}
