package com.hospital.registration.service;

import com.hospital.registration.model.Obligation;
import com.hospital.registration.repository.ObligationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ObligationService {

    private static final Logger logger = LoggerFactory.getLogger(ObligationService.class);

    private final ObligationRepository obligationRepository;

    public ObligationService(ObligationRepository obligationRepository) {
        this.obligationRepository = obligationRepository;
    }

    @Transactional
    public Obligation createObligation(String obligationId, UUID userId, String entityType,
                                        UUID entityId, String actionRequired, LocalDateTime expiresAt) {
        Obligation obligation = new Obligation();
        obligation.setObligationId(obligationId);
        obligation.setUserId(userId);
        obligation.setEntityType(entityType);
        obligation.setEntityId(entityId);
        obligation.setActionRequired(actionRequired);
        obligation.setExpiresAt(expiresAt);

        Obligation saved = obligationRepository.save(obligation);
        logger.info("Created obligation {} for user {} on entity {}/{}",
                    obligationId, userId, entityType, entityId);
        return saved;
    }

    @Transactional
    public void satisfyObligation(UUID obligationId, String justification) {
        obligationRepository.findById(obligationId).ifPresent(obligation -> {
            obligation.satisfy(justification);
            obligationRepository.save(obligation);
            logger.info("Satisfied obligation {} with justification", obligation.getObligationId());
        });
    }

    @Transactional
    public void satisfyObligationsByType(String obligationId, UUID userId, String justification) {
        List<Obligation> obligations = obligationRepository
                .findByObligationIdAndUserIdAndSatisfiedFalse(obligationId, userId);

        for (Obligation obligation : obligations) {
            obligation.satisfy(justification);
            obligationRepository.save(obligation);
        }

        if (!obligations.isEmpty()) {
            logger.info("Satisfied {} obligations of type {} for user {}",
                        obligations.size(), obligationId, userId);
        }
    }

    public List<Obligation> getPendingObligations(UUID userId) {
        return obligationRepository.findPendingObligations(userId, LocalDateTime.now());
    }

    public boolean hasUnsatisfiedObligations(UUID userId) {
        return !getPendingObligations(userId).isEmpty();
    }

    public List<Obligation> getObligationsForEntity(String entityType, UUID entityId) {
        return obligationRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId);
    }

    // Obligation enforcement methods for specific obligation types

    @Transactional
    public Obligation recordEmergencyAccess(UUID userId, UUID patientId, String justification) {
        // OBL-001: Emergency Access Justification
        Obligation obligation = createObligation(
                "OBL-001",
                userId,
                "PATIENT",
                patientId,
                "Provide justification for emergency access",
                null
        );
        obligation.satisfy(justification);
        return obligationRepository.save(obligation);
    }

    @Transactional
    public Obligation recordPhiAccess(UUID userId, String entityType, UUID entityId, String purpose) {
        // OBL-002: PHI Access Logging
        return createObligation(
                "OBL-002",
                userId,
                entityType,
                entityId,
                "PHI access logged for compliance",
                null
        );
    }

    @Transactional
    public Obligation recordDataExport(UUID userId, UUID datasetId, int recordCount) {
        // OBL-003: Data Export Notification
        Obligation obligation = createObligation(
                "OBL-003",
                userId,
                "EXPORT",
                datasetId,
                "Notify compliance officer of data export (" + recordCount + " records)",
                LocalDateTime.now().plusHours(24)
        );
        logger.warn("Data export requires compliance notification: {} records by user {}",
                    recordCount, userId);
        return obligation;
    }
}
