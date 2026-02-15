package com.hospital.registration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.model.AuditLog;
import com.hospital.registration.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditLogService {

    private static final Logger logger = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditLogService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AuditLog logAction(UUID userId, String action, String entityType, UUID entityId,
                               Object oldValues, Object newValues, String purpose,
                               String ipAddress, String userAgent) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setPurpose(purpose != null ? purpose : "REGISTRATION");
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);
        log.setTimestamp(LocalDateTime.now());

        try {
            if (oldValues != null) {
                log.setOldValues(objectMapper.writeValueAsString(oldValues));
            }
            if (newValues != null) {
                log.setNewValues(objectMapper.writeValueAsString(newValues));
            }
        } catch (JsonProcessingException e) {
            logger.error("Failed to serialize audit log values", e);
        }

        AuditLog saved = auditLogRepository.save(log);
        logger.info("Audit log created: action={}, entityType={}, entityId={}",
                    action, entityType, entityId);
        return saved;
    }

    @Transactional
    public void logPatientCreate(UUID userId, UUID patientId, Object patientData,
                                  String purpose, String ipAddress) {
        logAction(userId, "CREATE", "PATIENT", patientId, null, patientData, purpose, ipAddress, null);
    }

    @Transactional
    public void logPatientRead(UUID userId, UUID patientId, String purpose, String ipAddress) {
        logAction(userId, "READ", "PATIENT", patientId, null, null, purpose, ipAddress, null);
    }

    @Transactional
    public void logPatientUpdate(UUID userId, UUID patientId, Object oldValues,
                                  Object newValues, String purpose, String ipAddress) {
        logAction(userId, "UPDATE", "PATIENT", patientId, oldValues, newValues, purpose, ipAddress, null);
    }

    @Transactional
    public void logPatientSearch(UUID userId, String query, int resultCount,
                                  String purpose, String ipAddress) {
        Map<String, Object> searchDetails = new java.util.HashMap<>();
        searchDetails.put("query", query != null ? query : "");
        searchDetails.put("resultCount", resultCount);
        logAction(userId, "SEARCH", "PATIENT", UUID.randomUUID(), null, searchDetails, purpose, ipAddress, null);
    }
}
