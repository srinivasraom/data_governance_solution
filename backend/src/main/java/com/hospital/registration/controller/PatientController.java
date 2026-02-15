package com.hospital.registration.controller;

import com.hospital.registration.dto.DuplicateWarningResponse;
import com.hospital.registration.dto.PatientCreateRequest;
import com.hospital.registration.dto.PatientResponse;
import com.hospital.registration.security.UserPrincipal;
import com.hospital.registration.service.PatientService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    public ResponseEntity<?> createPatient(
            @Valid @RequestBody PatientCreateRequest request,
            @RequestParam(defaultValue = "false") boolean force,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {

        String purpose = getPurpose(httpRequest);
        String ipAddress = getClientIp(httpRequest);

        // Check for duplicates unless force=true
        if (!force) {
            List<PatientResponse> duplicates = patientService.findPotentialDuplicates(
                    request.getFullName(), request.getDateOfBirth());

            if (!duplicates.isEmpty()) {
                DuplicateWarningResponse warning = new DuplicateWarningResponse(
                        "Potential duplicate patient(s) found with matching name and date of birth",
                        duplicates,
                        "/patients?force=true"
                );
                return ResponseEntity.status(HttpStatus.CONFLICT).body(warning);
            }
        }

        PatientResponse response = patientService.createPatient(
                request, principal.getId(), purpose, ipAddress);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<PatientResponse>> searchPatients(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {

        String purpose = getPurpose(httpRequest);
        String ipAddress = getClientIp(httpRequest);

        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());

        Page<PatientResponse> patients = patientService.searchPatients(
                q, pageable, principal.getId(), purpose, ipAddress);

        return ResponseEntity.ok(patients);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientResponse> getPatient(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {

        String purpose = getPurpose(httpRequest);
        String ipAddress = getClientIp(httpRequest);

        PatientResponse patient;

        // Support both UUID and patientId (PAT-xxx) format
        if (id.startsWith("PAT-")) {
            patient = patientService.getPatientByPatientId(id, principal.getId(), purpose, ipAddress);
        } else {
            try {
                UUID uuid = UUID.fromString(id);
                patient = patientService.getPatient(uuid, principal.getId(), purpose, ipAddress);
            } catch (IllegalArgumentException e) {
                patient = patientService.getPatientByPatientId(id, principal.getId(), purpose, ipAddress);
            }
        }

        return ResponseEntity.ok(patient);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientResponse> updatePatient(
            @PathVariable UUID id,
            @Valid @RequestBody PatientCreateRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {

        String purpose = getPurpose(httpRequest);
        String ipAddress = getClientIp(httpRequest);

        PatientResponse updated = patientService.updatePatient(
                id, request, principal.getId(), purpose, ipAddress);

        return ResponseEntity.ok(updated);
    }

    private String getPurpose(HttpServletRequest request) {
        String purpose = request.getHeader("X-Access-Purpose");
        return purpose != null ? purpose : "REGISTRATION";
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
