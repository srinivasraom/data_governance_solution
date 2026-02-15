package com.hospital.registration.repository;

import com.hospital.registration.model.Obligation;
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
public interface ObligationRepository extends JpaRepository<Obligation, UUID> {

    List<Obligation> findByUserIdAndSatisfiedFalseOrderByCreatedAtDesc(UUID userId);

    List<Obligation> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, UUID entityId);

    @Query("SELECT o FROM Obligation o WHERE o.userId = :userId AND o.satisfied = false AND " +
           "(o.expiresAt IS NULL OR o.expiresAt > :now)")
    List<Obligation> findPendingObligations(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

    @Query("SELECT o FROM Obligation o WHERE o.obligationId = :obligationId AND o.satisfied = false " +
           "AND o.createdAt >= :since ORDER BY o.createdAt DESC")
    List<Obligation> findUnsatisfiedByTypeSince(@Param("obligationId") String obligationId,
                                                  @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(o) FROM Obligation o WHERE o.satisfied = false AND " +
           "(o.expiresAt IS NULL OR o.expiresAt > :now)")
    long countPendingObligations(@Param("now") LocalDateTime now);

    List<Obligation> findByObligationIdAndUserIdAndSatisfiedFalse(String obligationId, UUID userId);

    @Query("SELECT o FROM Obligation o WHERE o.createdAt BETWEEN :startDate AND :endDate ORDER BY o.createdAt DESC")
    List<Obligation> findByCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);

    Page<Obligation> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
