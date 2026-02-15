# Obligation Enforcement Policy
# Defines and enforces data governance obligations
package obligations

import future.keywords.in

# Obligation definitions
data.obligation_definitions = {
    "OBL-001": {
        "name": "Emergency Access Justification",
        "trigger": "EMERGENCY purpose used",
        "action": "Log justification reason",
        "enforcement_point": "PEP-2"
    },
    "OBL-002": {
        "name": "PHI Access Logging",
        "trigger": "PHI data accessed",
        "action": "Record access in audit log",
        "enforcement_point": "PEP-3"
    },
    "OBL-003": {
        "name": "Data Export Notification",
        "trigger": "Patient data exported",
        "action": "Notify compliance officer",
        "enforcement_point": "Business Layer"
    },
    "OBL-004": {
        "name": "Session Timeout",
        "trigger": "Session exceeds 15 minutes",
        "action": "Force logout and clear cache",
        "enforcement_point": "Frontend"
    },
    "OBL-005": {
        "name": "Account Lockout",
        "trigger": "Failed login attempts > 3",
        "action": "Lock account temporarily",
        "enforcement_point": "Auth Service"
    }
}

# Check if emergency access requires justification
requires_justification {
    input.purpose == "EMERGENCY"
}

# Check if justification is provided when required
justification_provided {
    requires_justification
    input.justification != ""
    count(input.justification) > 10  # Minimum justification length
}

# Deny emergency access without justification
deny_emergency_without_justification {
    requires_justification
    not justification_provided
}

# Get required obligations for the current request
required_obligations[obligation] {
    input.purpose == "EMERGENCY"
    obligation := "OBL-001"
}

required_obligations[obligation] {
    input.dataset_classification == "PHI"
    obligation := "OBL-002"
}

required_obligations[obligation] {
    input.action == "EXPORT"
    obligation := "OBL-003"
}

# Check if all required obligations are satisfied
all_obligations_satisfied {
    count(unsatisfied_obligations) == 0
}

# Get unsatisfied obligations
unsatisfied_obligations[obligation] {
    obligation := required_obligations[_]
    not obligation_satisfied(obligation)
}

# Check if specific obligation is satisfied
obligation_satisfied("OBL-001") {
    justification_provided
}

obligation_satisfied("OBL-002") {
    input.audit_log_enabled == true
}

obligation_satisfied("OBL-003") {
    input.compliance_notified == true
}

# Default: obligations without specific checks are satisfied
obligation_satisfied(obligation) {
    not obligation in ["OBL-001", "OBL-002", "OBL-003"]
}

# Generate obligation enforcement response
enforcement_response = {
    "required_obligations": required_obligations,
    "unsatisfied_obligations": unsatisfied_obligations,
    "all_satisfied": all_obligations_satisfied,
    "actions_required": actions_required
}

# Get actions required before proceeding
actions_required[action] {
    "OBL-001" in unsatisfied_obligations
    action := {
        "obligation": "OBL-001",
        "action": "Provide justification reason for emergency access",
        "field": "justification"
    }
}

actions_required[action] {
    "OBL-002" in unsatisfied_obligations
    action := {
        "obligation": "OBL-002",
        "action": "Enable audit logging for PHI access",
        "field": "audit_log_enabled"
    }
}

actions_required[action] {
    "OBL-003" in unsatisfied_obligations
    action := {
        "obligation": "OBL-003",
        "action": "Notify compliance officer before export",
        "field": "compliance_notified"
    }
}

# PHI access logging obligation
phi_access_log = log {
    input.dataset_classification == "PHI"
    log := {
        "obligation": "OBL-002",
        "user_id": input.user.id,
        "dataset_id": input.dataset_id,
        "action": input.action,
        "purpose": input.purpose,
        "timestamp": input.timestamp,
        "fields_accessed": input.fields_accessed
    }
}

# Emergency access audit record
emergency_access_audit = audit {
    input.purpose == "EMERGENCY"
    audit := {
        "obligation": "OBL-001",
        "user_id": input.user.id,
        "patient_id": input.patient_id,
        "justification": input.justification,
        "timestamp": input.timestamp,
        "action": input.action,
        "requires_review": true
    }
}

# Data export notification record
export_notification = notification {
    input.action == "EXPORT"
    notification := {
        "obligation": "OBL-003",
        "user_id": input.user.id,
        "dataset_id": input.dataset_id,
        "record_count": input.record_count,
        "timestamp": input.timestamp,
        "notify_email": "compliance@hospital.example.com"
    }
}

# Session timeout check
session_expired {
    input.session_duration_seconds > 900  # 15 minutes
}

# Account lockout check
account_should_lock {
    input.failed_login_attempts > 3
}

# Lockout duration in seconds
lockout_duration = 300  # 5 minutes

# Decision output for obligation enforcement
decision = {
    "obligations_required": required_obligations,
    "all_satisfied": all_obligations_satisfied,
    "unsatisfied": unsatisfied_obligations,
    "actions_required": actions_required,
    "proceed_allowed": all_obligations_satisfied
}
