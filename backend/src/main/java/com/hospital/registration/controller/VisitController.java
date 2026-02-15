package com.hospital.registration.controller;

import com.hospital.registration.dto.VisitCreateRequest;
import com.hospital.registration.dto.VisitResponse;
import com.hospital.registration.service.VisitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/visits")
@Tag(name = "Visits", description = "Patient visit management endpoints")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping
    @Operation(summary = "Create a new visit", description = "Record a new patient visit")
    public ResponseEntity<VisitResponse> createVisit(@Valid @RequestBody VisitCreateRequest request) {
        VisitResponse visit = visitService.createVisit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(visit);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get visit by ID", description = "Retrieve a specific visit by its ID")
    public ResponseEntity<VisitResponse> getVisitById(@PathVariable String id) {
        VisitResponse visit = visitService.getVisitById(id);
        return ResponseEntity.ok(visit);
    }

    @GetMapping
    @Operation(summary = "Search visits", description = "Search visits with optional filters")
    public ResponseEntity<Page<VisitResponse>> searchVisits(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) Boolean emergencyOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<VisitResponse> visits = visitService.searchVisits(startDate, endDate, emergencyOnly, page, size);
        return ResponseEntity.ok(visits);
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Get visits by patient", description = "Retrieve all visits for a specific patient")
    public ResponseEntity<Page<VisitResponse>> getVisitsByPatientId(
            @PathVariable String patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID patientUuid = UUID.fromString(patientId);
        Page<VisitResponse> visits = visitService.getVisitsByPatientId(patientUuid, page, size);
        return ResponseEntity.ok(visits);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update visit", description = "Update an existing visit")
    public ResponseEntity<VisitResponse> updateVisit(
            @PathVariable String id,
            @Valid @RequestBody VisitCreateRequest request) {
        VisitResponse visit = visitService.updateVisit(id, request);
        return ResponseEntity.ok(visit);
    }
}
