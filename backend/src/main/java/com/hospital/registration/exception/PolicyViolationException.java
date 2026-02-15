package com.hospital.registration.exception;

public class PolicyViolationException extends RuntimeException {

    private final String policyName;
    private final String reason;

    public PolicyViolationException(String policyName, String reason) {
        super(String.format("Policy violation: %s - %s", policyName, reason));
        this.policyName = policyName;
        this.reason = reason;
    }

    public String getPolicyName() {
        return policyName;
    }

    public String getReason() {
        return reason;
    }
}
