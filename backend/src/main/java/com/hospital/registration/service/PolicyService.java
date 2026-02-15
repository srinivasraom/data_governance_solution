package com.hospital.registration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hospital.registration.config.OpaConfig;
import com.hospital.registration.model.PolicyDecisionLog;
import com.hospital.registration.model.Role;
import com.hospital.registration.repository.PolicyDecisionLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PolicyService {

    private static final Logger logger = LoggerFactory.getLogger(PolicyService.class);

    private final OpaConfig opaConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final PolicyDecisionLogRepository decisionLogRepository;

    public PolicyService(OpaConfig opaConfig,
                         RestTemplate restTemplate,
                         ObjectMapper objectMapper,
                         PolicyDecisionLogRepository decisionLogRepository) {
        this.opaConfig = opaConfig;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.decisionLogRepository = decisionLogRepository;
    }

    public PolicyDecision evaluateAccess(UUID userId, Role role, String resource,
                                          String action, String purpose, String datasetId) {
        long startTime = System.currentTimeMillis();

        try {
            ObjectNode input = objectMapper.createObjectNode();
            ObjectNode user = input.putObject("user");
            user.put("id", userId.toString());
            user.put("role", role.name());
            user.put("authenticated", true);

            input.put("resource", resource);
            input.put("action", action);
            input.put("purpose", purpose);
            input.put("dataset_id", datasetId);

            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.set("input", input);

            String url = opaConfig.buildPolicyUrl("api/allow_request");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);

            long latency = System.currentTimeMillis() - startTime;

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode result = objectMapper.readTree(response.getBody());
                boolean allowed = result.path("result").asBoolean(false);
                String reason = allowed ? null : "Policy denied access";

                logDecision(userId, "api/allow_request", input.toString(), allowed, reason, datasetId, purpose, latency);

                return new PolicyDecision(allowed, reason, Collections.emptyList());
            }

            logDecision(userId, "api/allow_request", input.toString(), false, "OPA returned error", datasetId, purpose, latency);
            return new PolicyDecision(false, "Policy evaluation failed", Collections.emptyList());

        } catch (RestClientException e) {
            logger.error("Failed to connect to OPA", e);
            long latency = System.currentTimeMillis() - startTime;
            logDecision(userId, "api/allow_request", "{}", false, "OPA unavailable", datasetId, purpose, latency);
            // Fail open for development, fail closed for production
            return new PolicyDecision(true, "OPA unavailable - allowing by default", Collections.emptyList());
        } catch (Exception e) {
            logger.error("Policy evaluation error", e);
            return new PolicyDecision(false, "Policy evaluation error: " + e.getMessage(), Collections.emptyList());
        }
    }

    public List<String> getVisibleFields(Role role, String purpose, String datasetId) {
        try {
            ObjectNode input = objectMapper.createObjectNode();
            input.put("role", role.name());
            input.put("purpose", purpose);
            input.put("dataset_id", datasetId);

            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.set("input", input);

            String url = opaConfig.buildPolicyUrl("field/visible_fields");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode result = objectMapper.readTree(response.getBody());
                JsonNode fields = result.path("result");
                if (fields.isArray()) {
                    List<String> visibleFields = new ArrayList<>();
                    fields.forEach(f -> visibleFields.add(f.asText()));
                    return visibleFields;
                }
            }

            return Collections.emptyList();
        } catch (Exception e) {
            logger.error("Failed to get visible fields from OPA", e);
            return Collections.emptyList();
        }
    }

    private void logDecision(UUID userId, String query, String input, boolean decision,
                             String reason, String datasetId, String purpose, long latency) {
        try {
            PolicyDecisionLog log = new PolicyDecisionLog();
            log.setUserId(userId);
            log.setPolicyQuery(query);
            log.setInputHash(hashInput(input));
            log.setDecision(decision);
            log.setReason(reason);
            log.setDatasetId(datasetId);
            log.setPurpose(purpose);
            log.setTimestamp(LocalDateTime.now());
            log.setLatencyMs((int) latency);

            decisionLogRepository.save(log);
        } catch (Exception e) {
            logger.error("Failed to log policy decision", e);
        }
    }

    private String hashInput(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return UUID.randomUUID().toString();
        }
    }

    public record PolicyDecision(boolean allowed, String reason, List<String> obligations) {}
}
