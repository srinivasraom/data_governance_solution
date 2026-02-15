package com.hospital.registration.dto;

import java.util.List;

public class DuplicateWarningResponse {

    private String warning;
    private List<PatientResponse> potentialDuplicates;
    private String proceedUrl;

    public DuplicateWarningResponse() {}

    public DuplicateWarningResponse(String warning, List<PatientResponse> potentialDuplicates, String proceedUrl) {
        this.warning = warning;
        this.potentialDuplicates = potentialDuplicates;
        this.proceedUrl = proceedUrl;
    }

    public String getWarning() {
        return warning;
    }

    public void setWarning(String warning) {
        this.warning = warning;
    }

    public List<PatientResponse> getPotentialDuplicates() {
        return potentialDuplicates;
    }

    public void setPotentialDuplicates(List<PatientResponse> potentialDuplicates) {
        this.potentialDuplicates = potentialDuplicates;
    }

    public String getProceedUrl() {
        return proceedUrl;
    }

    public void setProceedUrl(String proceedUrl) {
        this.proceedUrl = proceedUrl;
    }
}
