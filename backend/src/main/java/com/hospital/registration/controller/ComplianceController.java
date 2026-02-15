package com.hospital.registration.controller;

import com.hospital.registration.dto.ComplianceReportResponse;
import com.hospital.registration.model.AuditLog;
import com.hospital.registration.model.Obligation;
import com.hospital.registration.model.PolicyDecisionLog;
import com.hospital.registration.service.ComplianceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/compliance")
@Tag(name = "Compliance", description = "Compliance reporting and audit endpoints (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class ComplianceController {

    private final ComplianceService complianceService;

    public ComplianceController(ComplianceService complianceService) {
        this.complianceService = complianceService;
    }

    @GetMapping("/report")
    @Operation(summary = "Generate compliance report", description = "Generate a comprehensive compliance report for the specified date range")
    public ResponseEntity<ComplianceReportResponse> generateReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        ComplianceReportResponse report = complianceService.generateReport(startDate, endDate);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Get audit logs", description = "Retrieve paginated audit logs")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Page<AuditLog> logs = complianceService.getAuditLogs(page, size);
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/policy-decisions")
    @Operation(summary = "Get policy decisions", description = "Retrieve paginated policy decision logs")
    public ResponseEntity<Page<PolicyDecisionLog>> getPolicyDecisions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Page<PolicyDecisionLog> decisions = complianceService.getPolicyDecisions(page, size);
        return ResponseEntity.ok(decisions);
    }

    @GetMapping("/obligations")
    @Operation(summary = "Get obligations", description = "Retrieve paginated obligation records")
    public ResponseEntity<Page<Obligation>> getObligations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Page<Obligation> obligations = complianceService.getObligations(page, size);
        return ResponseEntity.ok(obligations);
    }
}
