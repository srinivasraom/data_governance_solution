package com.hospital.registration.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hospital.registration.model.Role;
import com.hospital.registration.service.PolicyService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.*;

/**
 * PEP-3: Field-Level Filtering Aspect
 * Filters response fields based on OPA policy decisions
 */
@Aspect
@Component
public class FieldFilteringAspect {

    private static final Logger logger = LoggerFactory.getLogger(FieldFilteringAspect.class);

    private static final Set<String> SENSITIVE_FIELDS = Set.of(
            "fullName", "full_name",
            "dateOfBirth", "date_of_birth",
            "phone",
            "email",
            "address",
            "emergencyContactName", "emergency_contact_name",
            "emergencyContactPhone", "emergency_contact_phone"
    );

    private static final Map<String, String> MASK_PATTERNS = Map.of(
            "fullName", "***",
            "full_name", "***",
            "dateOfBirth", "****-**-**",
            "date_of_birth", "****-**-**",
            "phone", "***-***-****",
            "email", "***@***",
            "address", "***"
    );

    private final PolicyService policyService;
    private final ObjectMapper objectMapper;

    public FieldFilteringAspect(PolicyService policyService, ObjectMapper objectMapper) {
        this.policyService = policyService;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(org.springframework.web.bind.annotation.GetMapping) && " +
            "within(com.hospital.registration.controller..*)")
    public Object filterResponseFields(ProceedingJoinPoint joinPoint) throws Throwable {
        Object result = joinPoint.proceed();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal)) {
            return result;
        }

        UserPrincipal user = (UserPrincipal) auth.getPrincipal();

        // Get purpose and dataset from request attributes
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return result;
        }

        HttpServletRequest request = attrs.getRequest();
        String purpose = (String) request.getAttribute("policyPurpose");
        String datasetId = (String) request.getAttribute("policyDatasetId");

        if (purpose == null || datasetId == null) {
            return result;
        }

        // Get visible fields from OPA
        List<String> visibleFields = policyService.getVisibleFields(user.getRole(), purpose, datasetId);

        // If policy returns empty or "*", allow all fields
        if (visibleFields.isEmpty() || visibleFields.contains("*")) {
            return result;
        }

        // Filter the response
        return filterFields(result, visibleFields, user.getRole());
    }

    private Object filterFields(Object result, List<String> visibleFields, Role role) {
        try {
            if (result instanceof ResponseEntity<?> responseEntity) {
                Object body = responseEntity.getBody();
                if (body == null) {
                    return result;
                }

                Object filteredBody = filterObject(body, visibleFields);
                return ResponseEntity.status(responseEntity.getStatusCode())
                        .headers(responseEntity.getHeaders())
                        .body(filteredBody);
            }

            return filterObject(result, visibleFields);
        } catch (Exception e) {
            logger.error("Error filtering response fields", e);
            return result;
        }
    }

    private Object filterObject(Object obj, List<String> visibleFields) throws Exception {
        if (obj == null) {
            return null;
        }

        // Convert to JSON tree for manipulation
        JsonNode node = objectMapper.valueToTree(obj);

        if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                if (node.get(i).isObject()) {
                    filterObjectNode((ObjectNode) node.get(i), visibleFields);
                }
            }
        } else if (node.isObject()) {
            filterObjectNode((ObjectNode) node, visibleFields);
        }

        // Convert back to original type
        return objectMapper.treeToValue(node, obj.getClass());
    }

    private void filterObjectNode(ObjectNode node, List<String> visibleFields) {
        Set<String> visibleSet = new HashSet<>(visibleFields);
        Iterator<String> fieldNames = node.fieldNames();
        List<String> toMask = new ArrayList<>();

        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();
            if (SENSITIVE_FIELDS.contains(fieldName) && !visibleSet.contains(fieldName)) {
                toMask.add(fieldName);
            }

            // Recursively filter nested objects
            JsonNode fieldValue = node.get(fieldName);
            if (fieldValue != null && fieldValue.isObject()) {
                filterObjectNode((ObjectNode) fieldValue, visibleFields);
            } else if (fieldValue != null && fieldValue.isArray()) {
                for (int i = 0; i < fieldValue.size(); i++) {
                    if (fieldValue.get(i).isObject()) {
                        filterObjectNode((ObjectNode) fieldValue.get(i), visibleFields);
                    }
                }
            }
        }

        // Apply masking
        for (String field : toMask) {
            String mask = MASK_PATTERNS.getOrDefault(field, "***");
            node.put(field, mask);
        }
    }
}
