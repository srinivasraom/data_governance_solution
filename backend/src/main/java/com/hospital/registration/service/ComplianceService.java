package com.hospital.registration.service;

import com.hospital.registration.dto.ComplianceReportResponse;
import com.hospital.registration.dto.ComplianceReportResponse.*;
import com.hospital.registration.model.AuditLog;
import com.hospital.registration.model.Obligation;
import com.hospital.registration.model.PolicyDecisionLog;
import com.hospital.registration.model.Visit;
import com.hospital.registration.repository.AuditLogRepository;
import com.hospital.registration.repository.ObligationRepository;
import com.hospital.registration.repository.PolicyDecisionLogRepository;
import com.hospital.registration.repository.VisitRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ComplianceService {

    private final AuditLogRepository auditLogRepository;
    private final PolicyDecisionLogRepository policyDecisionLogRepository;
    private final ObligationRepository obligationRepository;
    private final VisitRepository visitRepository;

    public ComplianceService(
            AuditLogRepository auditLogRepository,
            PolicyDecisionLogRepository policyDecisionLogRepository,
            ObligationRepository obligationRepository,
            VisitRepository visitRepository) {
        this.auditLogRepository = auditLogRepository;
        this.policyDecisionLogRepository = policyDecisionLogRepository;
        this.obligationRepository = obligationRepository;
        this.visitRepository = visitRepository;
    }

    @Transactional(readOnly = true)
    public ComplianceReportResponse generateReport(LocalDateTime startDate, LocalDateTime endDate) {
        ComplianceReportResponse response = new ComplianceReportResponse();
        response.setGeneratedAt(LocalDateTime.now());
        response.setReportPeriod(formatPeriod(startDate, endDate));

        response.setAuditSummary(generateAuditSummary(startDate, endDate));
        response.setPolicyDecisionSummary(generatePolicyDecisionSummary(startDate, endDate));
        response.setObligationSummary(generateObligationSummary(startDate, endDate));
        response.setEmergencyAccessRecords(getEmergencyAccessRecords(startDate, endDate));
        response.setTopDataAccessPatterns(getTopDataAccessPatterns(startDate, endDate));

        return response;
    }

    private String formatPeriod(LocalDateTime startDate, LocalDateTime endDate) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        return startDate.format(formatter) + " to " + endDate.format(formatter);
    }

    private AuditSummary generateAuditSummary(LocalDateTime startDate, LocalDateTime endDate) {
        AuditSummary summary = new AuditSummary();

        List<AuditLog> logs = auditLogRepository.findByTimestampBetween(startDate, endDate);
        summary.setTotalAuditLogs(logs.size());

        // Count by action
        Map<String, Long> actionCounts = logs.stream()
                .collect(Collectors.groupingBy(AuditLog::getAction, Collectors.counting()));
        summary.setActionCounts(actionCounts);

        // Count by user (using userId)
        Map<String, Long> userCounts = logs.stream()
                .filter(log -> log.getUserId() != null)
                .collect(Collectors.groupingBy(log -> log.getUserId().toString(), Collectors.counting()));
        summary.setUserActivityCounts(userCounts);

        // PHI access count (patients, visits entity types)
        long phiCount = logs.stream()
                .filter(log -> "PATIENT".equals(log.getEntityType()) || "VISIT".equals(log.getEntityType()))
                .count();
        summary.setPhiAccessCount(phiCount);

        return summary;
    }

    private PolicyDecisionSummary generatePolicyDecisionSummary(LocalDateTime startDate, LocalDateTime endDate) {
        PolicyDecisionSummary summary = new PolicyDecisionSummary();

        List<PolicyDecisionLog> decisions = policyDecisionLogRepository.findByTimestampBetween(startDate, endDate);
        summary.setTotalDecisions(decisions.size());

        long allowed = decisions.stream().filter(PolicyDecisionLog::getDecision).count();
        summary.setAllowedDecisions(allowed);
        summary.setDeniedDecisions(decisions.size() - allowed);

        // Group by dataset
        Map<String, Long> byDataset = decisions.stream()
                .filter(d -> d.getDatasetId() != null)
                .collect(Collectors.groupingBy(PolicyDecisionLog::getDatasetId, Collectors.counting()));
        summary.setDecisionsByDataset(byDataset);

        // Group by purpose
        Map<String, Long> byPurpose = decisions.stream()
                .filter(d -> d.getPurpose() != null)
                .collect(Collectors.groupingBy(PolicyDecisionLog::getPurpose, Collectors.counting()));
        summary.setDecisionsByPurpose(byPurpose);

        return summary;
    }

    private ObligationSummary generateObligationSummary(LocalDateTime startDate, LocalDateTime endDate) {
        ObligationSummary summary = new ObligationSummary();

        List<Obligation> obligations = obligationRepository.findByCreatedAtBetween(startDate, endDate);
        summary.setTotalObligations(obligations.size());

        // Group by type
        Map<String, Long> byType = obligations.stream()
                .filter(o -> o.getObligationId() != null)
                .collect(Collectors.groupingBy(Obligation::getObligationId, Collectors.counting()));
        summary.setObligationsByType(byType);

        // Group by status (derived from satisfied field)
        Map<String, Long> byStatus = obligations.stream()
                .collect(Collectors.groupingBy(
                        o -> Boolean.TRUE.equals(o.getSatisfied()) ? "SATISFIED" : "PENDING",
                        Collectors.counting()));
        summary.setObligationsByStatus(byStatus);

        return summary;
    }

    private List<EmergencyAccessRecord> getEmergencyAccessRecords(LocalDateTime startDate, LocalDateTime endDate) {
        Page<Visit> emergencyVisits = visitRepository.findEmergencyVisits(PageRequest.of(0, 100));

        return emergencyVisits.getContent().stream()
                .filter(v -> v.getCreatedAt().isAfter(startDate) && v.getCreatedAt().isBefore(endDate))
                .map(visit -> {
                    EmergencyAccessRecord record = new EmergencyAccessRecord();
                    record.setVisitId(visit.getVisitId());
                    record.setPatientId(visit.getPatient().getId().toString());
                    record.setUsername(visit.getCreatedBy());
                    record.setAccessTime(visit.getCreatedAt());
                    record.setJustification(visit.getEmergencyJustification());
                    return record;
                })
                .collect(Collectors.toList());
    }

    private List<DataAccessPattern> getTopDataAccessPatterns(LocalDateTime startDate, LocalDateTime endDate) {
        List<AuditLog> logs = auditLogRepository.findByTimestampBetween(startDate, endDate);

        // Group by entityType + action
        Map<String, Long> patterns = logs.stream()
                .filter(log -> log.getEntityType() != null && log.getAction() != null)
                .collect(Collectors.groupingBy(
                        log -> log.getEntityType() + ":" + log.getAction(),
                        Collectors.counting()
                ));

        // Sort by count and take top 10
        return patterns.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .map(entry -> {
                    String[] parts = entry.getKey().split(":");
                    DataAccessPattern pattern = new DataAccessPattern();
                    pattern.setResourceType(parts[0]);
                    pattern.setAction(parts.length > 1 ? parts[1] : "UNKNOWN");
                    pattern.setCount(entry.getValue());
                    pattern.setPeriod(formatPeriod(startDate, endDate));
                    return pattern;
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAuditLogs(int page, int size) {
        return auditLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<PolicyDecisionLog> getPolicyDecisions(int page, int size) {
        return policyDecisionLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Obligation> getObligations(int page, int size) {
        return obligationRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
    }
}
