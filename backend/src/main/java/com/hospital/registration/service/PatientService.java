package com.hospital.registration.service;

import com.hospital.registration.dto.PatientCreateRequest;
import com.hospital.registration.dto.PatientResponse;
import com.hospital.registration.exception.ResourceNotFoundException;
import com.hospital.registration.model.Patient;
import com.hospital.registration.repository.PatientRepository;
import com.hospital.registration.security.ObligationEnforcer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PatientService {

    private static final Logger logger = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final AuditLogService auditLogService;
    private final ObligationEnforcer obligationEnforcer;

    public PatientService(PatientRepository patientRepository,
                          AuditLogService auditLogService,
                          ObligationEnforcer obligationEnforcer) {
        this.patientRepository = patientRepository;
        this.auditLogService = auditLogService;
        this.obligationEnforcer = obligationEnforcer;
    }

    @Transactional
    public PatientResponse createPatient(PatientCreateRequest request, UUID userId,
                                          String purpose, String ipAddress) {
        logger.info("Creating new patient: {} (by user {})", request.getFullName(), userId);

        Patient patient = new Patient();
        patient.setFullName(request.getFullName());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setEmail(request.getEmail());
        patient.setAddress(request.getAddress());
        patient.setEmergencyContactName(request.getEmergencyContactName());
        patient.setEmergencyContactPhone(request.getEmergencyContactPhone());
        patient.setCreatedBy(userId);

        Patient saved = patientRepository.save(patient);

        // Log audit trail (OBL-002: PHI Access Logging)
        auditLogService.logPatientCreate(userId, saved.getId(), request, purpose, ipAddress);

        // Record PHI access obligation
        obligationEnforcer.recordPhiAccess(userId, "PATIENT", saved.getId(), purpose);

        logger.info("Patient created successfully: {} (patientId: {})",
                    saved.getFullName(), saved.getPatientId());

        return PatientResponse.from(saved);
    }

    public List<PatientResponse> findPotentialDuplicates(String fullName, java.time.LocalDate dateOfBirth) {
        List<Patient> duplicates = patientRepository.findPotentialDuplicates(fullName, dateOfBirth);
        return duplicates.stream()
                .map(PatientResponse::from)
                .toList();
    }

    public boolean hasPotentialDuplicates(String fullName, java.time.LocalDate dateOfBirth) {
        return !patientRepository.findPotentialDuplicates(fullName, dateOfBirth).isEmpty();
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatient(UUID id, UUID userId, String purpose, String ipAddress) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", id.toString()));

        // Log audit trail
        auditLogService.logPatientRead(userId, id, purpose, ipAddress);

        // Record PHI access obligation
        obligationEnforcer.recordPhiAccess(userId, "PATIENT", id, purpose);

        return PatientResponse.from(patient);
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatientByPatientId(String patientId, UUID userId,
                                                   String purpose, String ipAddress) {
        Patient patient = patientRepository.findByPatientId(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", patientId));

        // Log audit trail
        auditLogService.logPatientRead(userId, patient.getId(), purpose, ipAddress);

        // Record PHI access obligation
        obligationEnforcer.recordPhiAccess(userId, "PATIENT", patient.getId(), purpose);

        return PatientResponse.from(patient);
    }

    @Transactional(readOnly = true)
    public Page<PatientResponse> searchPatients(String query, Pageable pageable,
                                                  UUID userId, String purpose, String ipAddress) {
        Page<Patient> patients;

        if (query == null || query.isBlank()) {
            patients = patientRepository.findAll(pageable);
        } else {
            patients = patientRepository.searchPatients(query.trim(), pageable);
        }

        // Log search action
        auditLogService.logPatientSearch(userId, query, (int) patients.getTotalElements(), purpose, ipAddress);

        return patients.map(PatientResponse::from);
    }

    @Transactional
    public PatientResponse updatePatient(UUID id, PatientCreateRequest request,
                                          UUID userId, String purpose, String ipAddress) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", id.toString()));

        // Capture old values for audit
        PatientResponse oldValues = PatientResponse.from(patient);

        // Update fields
        patient.setFullName(request.getFullName());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setEmail(request.getEmail());
        patient.setAddress(request.getAddress());
        patient.setEmergencyContactName(request.getEmergencyContactName());
        patient.setEmergencyContactPhone(request.getEmergencyContactPhone());

        Patient updated = patientRepository.save(patient);

        // Log audit trail with old/new values
        auditLogService.logPatientUpdate(userId, id, oldValues, request, purpose, ipAddress);

        // Record PHI access obligation
        obligationEnforcer.recordPhiAccess(userId, "PATIENT", id, purpose);

        logger.info("Patient updated: {} (by user {})", updated.getPatientId(), userId);

        return PatientResponse.from(updated);
    }

    public boolean exists(UUID id) {
        return patientRepository.existsById(id);
    }

    public boolean existsByPatientId(String patientId) {
        return patientRepository.existsByPatientId(patientId);
    }
}
