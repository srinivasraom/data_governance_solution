package com.hospital.registration.exception;

import java.util.List;

public class ObligationNotSatisfiedException extends RuntimeException {

    private final List<String> unsatisfiedObligations;
    private final List<String> requiredActions;

    public ObligationNotSatisfiedException(List<String> unsatisfiedObligations, List<String> requiredActions) {
        super("Unsatisfied obligations: " + String.join(", ", unsatisfiedObligations));
        this.unsatisfiedObligations = unsatisfiedObligations;
        this.requiredActions = requiredActions;
    }

    public List<String> getUnsatisfiedObligations() {
        return unsatisfiedObligations;
    }

    public List<String> getRequiredActions() {
        return requiredActions;
    }
}
