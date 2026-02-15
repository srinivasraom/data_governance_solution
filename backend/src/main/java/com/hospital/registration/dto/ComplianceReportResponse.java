package com.hospital.registration.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ComplianceReportResponse {
    private LocalDateTime generatedAt;
    private String reportPeriod;
    private AuditSummary auditSummary;
    private PolicyDecisionSummary policyDecisionSummary;
    private ObligationSummary obligationSummary;
    private List<EmergencyAccessRecord> emergencyAccessRecords;
    private List<DataAccessPattern> topDataAccessPatterns;

    public static class AuditSummary {
        private long totalAuditLogs;
        private Map<String, Long> actionCounts;
        private Map<String, Long> userActivityCounts;
        private long phiAccessCount;

        public long getTotalAuditLogs() {
            return totalAuditLogs;
        }

        public void setTotalAuditLogs(long totalAuditLogs) {
            this.totalAuditLogs = totalAuditLogs;
        }

        public Map<String, Long> getActionCounts() {
            return actionCounts;
        }

        public void setActionCounts(Map<String, Long> actionCounts) {
            this.actionCounts = actionCounts;
        }

        public Map<String, Long> getUserActivityCounts() {
            return userActivityCounts;
        }

        public void setUserActivityCounts(Map<String, Long> userActivityCounts) {
            this.userActivityCounts = userActivityCounts;
        }

        public long getPhiAccessCount() {
            return phiAccessCount;
        }

        public void setPhiAccessCount(long phiAccessCount) {
            this.phiAccessCount = phiAccessCount;
        }
    }

    public static class PolicyDecisionSummary {
        private long totalDecisions;
        private long allowedDecisions;
        private long deniedDecisions;
        private Map<String, Long> decisionsByDataset;
        private Map<String, Long> decisionsByPurpose;

        public long getTotalDecisions() {
            return totalDecisions;
        }

        public void setTotalDecisions(long totalDecisions) {
            this.totalDecisions = totalDecisions;
        }

        public long getAllowedDecisions() {
            return allowedDecisions;
        }

        public void setAllowedDecisions(long allowedDecisions) {
            this.allowedDecisions = allowedDecisions;
        }

        public long getDeniedDecisions() {
            return deniedDecisions;
        }

        public void setDeniedDecisions(long deniedDecisions) {
            this.deniedDecisions = deniedDecisions;
        }

        public Map<String, Long> getDecisionsByDataset() {
            return decisionsByDataset;
        }

        public void setDecisionsByDataset(Map<String, Long> decisionsByDataset) {
            this.decisionsByDataset = decisionsByDataset;
        }

        public Map<String, Long> getDecisionsByPurpose() {
            return decisionsByPurpose;
        }

        public void setDecisionsByPurpose(Map<String, Long> decisionsByPurpose) {
            this.decisionsByPurpose = decisionsByPurpose;
        }
    }

    public static class ObligationSummary {
        private long totalObligations;
        private Map<String, Long> obligationsByType;
        private Map<String, Long> obligationsByStatus;

        public long getTotalObligations() {
            return totalObligations;
        }

        public void setTotalObligations(long totalObligations) {
            this.totalObligations = totalObligations;
        }

        public Map<String, Long> getObligationsByType() {
            return obligationsByType;
        }

        public void setObligationsByType(Map<String, Long> obligationsByType) {
            this.obligationsByType = obligationsByType;
        }

        public Map<String, Long> getObligationsByStatus() {
            return obligationsByStatus;
        }

        public void setObligationsByStatus(Map<String, Long> obligationsByStatus) {
            this.obligationsByStatus = obligationsByStatus;
        }
    }

    public static class EmergencyAccessRecord {
        private String visitId;
        private String patientId;
        private String username;
        private LocalDateTime accessTime;
        private String justification;

        public String getVisitId() {
            return visitId;
        }

        public void setVisitId(String visitId) {
            this.visitId = visitId;
        }

        public String getPatientId() {
            return patientId;
        }

        public void setPatientId(String patientId) {
            this.patientId = patientId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public LocalDateTime getAccessTime() {
            return accessTime;
        }

        public void setAccessTime(LocalDateTime accessTime) {
            this.accessTime = accessTime;
        }

        public String getJustification() {
            return justification;
        }

        public void setJustification(String justification) {
            this.justification = justification;
        }
    }

    public static class DataAccessPattern {
        private String resourceType;
        private String action;
        private long count;
        private String period;

        public String getResourceType() {
            return resourceType;
        }

        public void setResourceType(String resourceType) {
            this.resourceType = resourceType;
        }

        public String getAction() {
            return action;
        }

        public void setAction(String action) {
            this.action = action;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }

        public String getPeriod() {
            return period;
        }

        public void setPeriod(String period) {
            this.period = period;
        }
    }

    // Getters and Setters
    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getReportPeriod() {
        return reportPeriod;
    }

    public void setReportPeriod(String reportPeriod) {
        this.reportPeriod = reportPeriod;
    }

    public AuditSummary getAuditSummary() {
        return auditSummary;
    }

    public void setAuditSummary(AuditSummary auditSummary) {
        this.auditSummary = auditSummary;
    }

    public PolicyDecisionSummary getPolicyDecisionSummary() {
        return policyDecisionSummary;
    }

    public void setPolicyDecisionSummary(PolicyDecisionSummary policyDecisionSummary) {
        this.policyDecisionSummary = policyDecisionSummary;
    }

    public ObligationSummary getObligationSummary() {
        return obligationSummary;
    }

    public void setObligationSummary(ObligationSummary obligationSummary) {
        this.obligationSummary = obligationSummary;
    }

    public List<EmergencyAccessRecord> getEmergencyAccessRecords() {
        return emergencyAccessRecords;
    }

    public void setEmergencyAccessRecords(List<EmergencyAccessRecord> emergencyAccessRecords) {
        this.emergencyAccessRecords = emergencyAccessRecords;
    }

    public List<DataAccessPattern> getTopDataAccessPatterns() {
        return topDataAccessPatterns;
    }

    public void setTopDataAccessPatterns(List<DataAccessPattern> topDataAccessPatterns) {
        this.topDataAccessPatterns = topDataAccessPatterns;
    }
}
