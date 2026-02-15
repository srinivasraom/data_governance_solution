package com.hospital.registration.security;

import com.hospital.registration.exception.ObligationNotSatisfiedException;
import com.hospital.registration.model.Obligation;
import com.hospital.registration.service.ObligationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class ObligationEnforcer {

    private static final Logger logger = LoggerFactory.getLogger(ObligationEnforcer.class);

    private final ObligationService obligationService;

    public ObligationEnforcer(ObligationService obligationService) {
        this.obligationService = obligationService;
    }

    public void checkPendingObligations(UUID userId) {
        List<Obligation> pending = obligationService.getPendingObligations(userId);

        if (!pending.isEmpty()) {
            List<String> unsatisfied = pending.stream()
                    .map(Obligation::getObligationId)
                    .distinct()
                    .toList();

            List<String> actions = pending.stream()
                    .map(Obligation::getActionRequired)
                    .distinct()
                    .toList();

            logger.warn("User {} has {} pending obligations: {}", userId, pending.size(), unsatisfied);
            throw new ObligationNotSatisfiedException(unsatisfied, actions);
        }
    }

    public void enforceEmergencyJustification(UUID userId, UUID patientId, String purpose, String justification) {
        if ("EMERGENCY".equals(purpose)) {
            if (justification == null || justification.length() < 10) {
                throw new ObligationNotSatisfiedException(
                        List.of("OBL-001"),
                        List.of("Emergency access requires justification (minimum 10 characters)")
                );
            }
            obligationService.recordEmergencyAccess(userId, patientId, justification);
            logger.info("Emergency access justified for user {} accessing patient {}", userId, patientId);
        }
    }

    public void recordPhiAccess(UUID userId, String entityType, UUID entityId, String purpose) {
        // OBL-002: Automatically log PHI access
        obligationService.recordPhiAccess(userId, entityType, entityId, purpose);
    }

    public boolean requiresEmergencyJustification(String purpose) {
        return "EMERGENCY".equals(purpose);
    }
}
