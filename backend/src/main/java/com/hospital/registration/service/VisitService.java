package com.hospital.registration.service;

import com.hospital.registration.dto.VisitCreateRequest;
import com.hospital.registration.dto.VisitResponse;
import com.hospital.registration.exception.ResourceNotFoundException;
import com.hospital.registration.exception.ValidationException;
import com.hospital.registration.model.Doctor;
import com.hospital.registration.model.Patient;
import com.hospital.registration.model.Visit;
import com.hospital.registration.repository.DoctorRepository;
import com.hospital.registration.repository.PatientRepository;
import com.hospital.registration.repository.VisitRepository;
import com.hospital.registration.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class VisitService {

    private final VisitRepository visitRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AuditLogService auditLogService;
    private final ObligationService obligationService;

    public VisitService(
            VisitRepository visitRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AuditLogService auditLogService,
            ObligationService obligationService) {
        this.visitRepository = visitRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.auditLogService = auditLogService;
        this.obligationService = obligationService;
    }

    @Transactional
    public VisitResponse createVisit(VisitCreateRequest request) {
        UserPrincipal currentUser = getCurrentUser();

        UUID patientUuid = UUID.fromString(request.getPatientId());
        Patient patient = patientRepository.findById(patientUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", request.getPatientId()));

        Doctor doctor = null;
        if (request.getDoctorId() != null) {
            UUID doctorUuid = UUID.fromString(request.getDoctorId());
            doctor = doctorRepository.findById(doctorUuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor", request.getDoctorId()));
        }

        if (Boolean.TRUE.equals(request.getIsEmergency())) {
            if (request.getEmergencyJustification() == null || request.getEmergencyJustification().trim().isEmpty()) {
                throw new ValidationException("Emergency justification is required for emergency visits");
            }

            // OBL-004: Record emergency access with justification
            obligationService.recordEmergencyAccess(
                    currentUser.getId(),
                    patient.getId(),
                    request.getEmergencyJustification()
            );
        }

        Visit visit = new Visit();
        visit.setPatient(patient);
        visit.setDoctor(doctor);
        visit.setVisitDate(request.getVisitDate());
        visit.setVisitType(request.getVisitType());
        visit.setChiefComplaint(request.getChiefComplaint());
        visit.setDiagnosis(request.getDiagnosis());
        visit.setNotes(request.getNotes());
        visit.setIsEmergency(request.getIsEmergency());
        visit.setEmergencyJustification(request.getEmergencyJustification());
        visit.setCreatedBy(currentUser.getUsername());

        Visit savedVisit = visitRepository.save(visit);

        // Audit log for visit creation
        auditLogService.logAction(
                currentUser.getId(),
                "CREATE",
                "VISIT",
                patient.getId(),
                null,
                savedVisit,
                "REGISTRATION",
                null,
                null
        );

        // OBL-002: Log PHI access
        obligationService.recordPhiAccess(
                currentUser.getId(),
                "VISIT",
                patient.getId(),
                "REGISTRATION"
        );

        return VisitResponse.fromEntity(savedVisit);
    }

    @Transactional(readOnly = true)
    public VisitResponse getVisitById(String id) {
        Visit visit = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", id));

        UserPrincipal currentUser = getCurrentUser();

        // Audit log for visit read
        auditLogService.logAction(
                currentUser.getId(),
                "READ",
                "VISIT",
                visit.getPatient().getId(),
                null,
                null,
                "TREATMENT",
                null,
                null
        );

        // OBL-002: Log PHI access
        obligationService.recordPhiAccess(
                currentUser.getId(),
                "VISIT",
                visit.getPatient().getId(),
                "TREATMENT"
        );

        return VisitResponse.fromEntity(visit);
    }

    @Transactional(readOnly = true)
    public Page<VisitResponse> getVisitsByPatientId(UUID patientId, int page, int size) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient", patientId.toString());
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Visit> visits = visitRepository.findByPatientId(patientId, pageable);

        UserPrincipal currentUser = getCurrentUser();

        // Audit log for patient visits read
        auditLogService.logPatientRead(
                currentUser.getId(),
                patientId,
                "TREATMENT",
                null
        );

        return visits.map(VisitResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<VisitResponse> searchVisits(
            LocalDateTime startDate,
            LocalDateTime endDate,
            Boolean emergencyOnly,
            int page,
            int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Visit> visits;

        if (Boolean.TRUE.equals(emergencyOnly)) {
            visits = visitRepository.findEmergencyVisits(pageable);
        } else if (startDate != null && endDate != null) {
            visits = visitRepository.findByDateRange(startDate, endDate, pageable);
        } else {
            visits = visitRepository.findAllOrderByVisitDateDesc(pageable);
        }

        return visits.map(VisitResponse::fromEntity);
    }

    @Transactional
    public VisitResponse updateVisit(String id, VisitCreateRequest request) {
        UserPrincipal currentUser = getCurrentUser();

        Visit visit = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", id));

        if (request.getDoctorId() != null) {
            UUID doctorUuid = UUID.fromString(request.getDoctorId());
            Doctor doctor = doctorRepository.findById(doctorUuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor", request.getDoctorId()));
            visit.setDoctor(doctor);
        }

        visit.setVisitDate(request.getVisitDate());
        visit.setVisitType(request.getVisitType());
        visit.setChiefComplaint(request.getChiefComplaint());
        visit.setDiagnosis(request.getDiagnosis());
        visit.setNotes(request.getNotes());

        if (Boolean.TRUE.equals(request.getIsEmergency()) && !Boolean.TRUE.equals(visit.getIsEmergency())) {
            if (request.getEmergencyJustification() == null || request.getEmergencyJustification().trim().isEmpty()) {
                throw new ValidationException("Emergency justification is required for emergency visits");
            }
            visit.setIsEmergency(true);
            visit.setEmergencyJustification(request.getEmergencyJustification());

            obligationService.recordEmergencyAccess(
                    currentUser.getId(),
                    visit.getPatient().getId(),
                    request.getEmergencyJustification()
            );
        }

        Visit savedVisit = visitRepository.save(visit);

        // Audit log for visit update
        auditLogService.logAction(
                currentUser.getId(),
                "UPDATE",
                "VISIT",
                visit.getPatient().getId(),
                null,
                savedVisit,
                "TREATMENT",
                null,
                null
        );

        return VisitResponse.fromEntity(savedVisit);
    }

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
