package com.hospital.registration.security;

import com.hospital.registration.exception.PolicyViolationException;
import com.hospital.registration.service.PolicyService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PEP-2: API Gateway Policy Enforcement Filter
 * Evaluates OPA policies for every authenticated API request
 */
@Component
@Order(2)
public class PolicyEnforcementFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(PolicyEnforcementFilter.class);

    private static final Pattern PATIENTS_PATTERN = Pattern.compile("/patients(?:/([^/]+))?");
    private static final Pattern VISITS_PATTERN = Pattern.compile("/patients/([^/]+)/visits(?:/([^/]+))?");

    private static final Map<String, String> METHOD_TO_ACTION = Map.of(
            "GET", "READ",
            "POST", "CREATE",
            "PUT", "UPDATE",
            "DELETE", "DELETE"
    );

    private final PolicyService policyService;

    public PolicyEnforcementFilter(PolicyService policyService) {
        this.policyService = policyService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Skip policy check for unauthenticated requests (they'll be rejected by security)
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserPrincipal)) {
            filterChain.doFilter(request, response);
            return;
        }

        UserPrincipal user = (UserPrincipal) auth.getPrincipal();
        String path = request.getRequestURI().replace("/api", "");
        String method = request.getMethod();
        String purpose = request.getHeader("X-Access-Purpose");

        // Skip policy check for auth and reference data endpoints
        if (path.startsWith("/auth") || path.equals("/departments") || path.equals("/doctors")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Determine resource and dataset
        String resource = extractResource(path);
        String datasetId = mapResourceToDataset(resource);
        String action = METHOD_TO_ACTION.getOrDefault(method, "READ");

        if (purpose == null || purpose.isEmpty()) {
            purpose = "REGISTRATION"; // Default purpose
        }

        try {
            PolicyService.PolicyDecision decision = policyService.evaluateAccess(
                    user.getId(),
                    user.getRole(),
                    resource,
                    action,
                    purpose,
                    datasetId
            );

            if (!decision.allowed()) {
                logger.warn("Policy denied access: user={}, resource={}, action={}, reason={}",
                           user.getUsername(), resource, action, decision.reason());
                throw new PolicyViolationException("access_denied", decision.reason());
            }

            // Store context for downstream use
            request.setAttribute("policyPurpose", purpose);
            request.setAttribute("policyDatasetId", datasetId);

            filterChain.doFilter(request, response);

        } catch (PolicyViolationException e) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":{\"code\":\"AUTHORIZATION_ERROR\",\"message\":\"" + e.getReason() + "\"}}"
            );
        }
    }

    private String extractResource(String path) {
        // Match /visits/* endpoints (including /visits/patient/{id})
        if (path.startsWith("/visits")) {
            return "visits";
        }

        Matcher visitsMatcher = VISITS_PATTERN.matcher(path);
        if (visitsMatcher.matches()) {
            return "visits";
        }

        Matcher patientsMatcher = PATIENTS_PATTERN.matcher(path);
        if (patientsMatcher.matches()) {
            return "patients";
        }

        if (path.startsWith("/compliance")) {
            return "compliance";
        }

        return "unknown";
    }

    private String mapResourceToDataset(String resource) {
        return switch (resource) {
            case "patients" -> "DS-001";
            case "visits" -> "DS-002";
            case "users" -> "DS-003";
            case "departments" -> "DS-004";
            case "doctors" -> "DS-005";
            case "compliance" -> "DS-006";
            default -> "UNKNOWN";
        };
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        boolean skip = path.contains("/actuator") ||
               path.contains("/swagger") ||
               path.contains("/api-docs") ||
               path.endsWith(".html") ||
               path.endsWith(".css") ||
               path.endsWith(".js") ||
               path.contains("/webjars") ||
               path.contains("/docs-test");

        logger.debug("PolicyFilter skip={} for path={}", skip, path);
        return skip;
    }
}
