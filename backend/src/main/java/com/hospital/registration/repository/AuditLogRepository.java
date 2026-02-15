package com.hospital.registration.repository;

import com.hospital.registration.model.AuditLog;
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
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByUserIdOrderByTimestampDesc(UUID userId, Pageable pageable);

    Page<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampDesc(
            String entityType, UUID entityId, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.timestamp >= :since ORDER BY a.timestamp DESC")
    List<AuditLog> findRecentLogs(@Param("since") LocalDateTime since);

    @Query("SELECT a FROM AuditLog a WHERE a.purpose = :purpose AND a.timestamp >= :since ORDER BY a.timestamp DESC")
    List<AuditLog> findByPurposeSince(@Param("purpose") String purpose, @Param("since") LocalDateTime since);

    @Query("SELECT a FROM AuditLog a WHERE a.entityType = 'PATIENT' AND a.timestamp >= :since ORDER BY a.timestamp DESC")
    List<AuditLog> findPhiAccessSince(@Param("since") LocalDateTime since);

    @Query("SELECT a FROM AuditLog a WHERE a.purpose = 'EMERGENCY' AND a.timestamp >= :since ORDER BY a.timestamp DESC")
    List<AuditLog> findEmergencyAccessSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.userId = :userId AND a.action = :action AND a.timestamp >= :since")
    long countUserActionsSince(@Param("userId") UUID userId, @Param("action") String action,
                               @Param("since") LocalDateTime since);

    @Query("SELECT a FROM AuditLog a WHERE a.timestamp BETWEEN :startDate AND :endDate ORDER BY a.timestamp DESC")
    List<AuditLog> findByTimestampBetween(@Param("startDate") LocalDateTime startDate,
                                          @Param("endDate") LocalDateTime endDate);

    Page<AuditLog> findAllByOrderByTimestampDesc(Pageable pageable);
}
