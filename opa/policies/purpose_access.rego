# Purpose-Based Access Control Policy
# Ensures data access is only allowed with a valid declared purpose
package purpose

import future.keywords.in

default allow_with_purpose = false

# Allow access if purpose is valid and matches the action
allow_with_purpose {
    input.user.authenticated == true
    valid_purpose(input.purpose)
    role_can_use_purpose(input.user.role, input.purpose)
    purpose_permits_action(input.purpose, input.action)
}

# Check if purpose is a known valid purpose
valid_purpose(purpose) {
    purpose in data.valid_purposes
}

data.valid_purposes = [
    "REGISTRATION",
    "TREATMENT",
    "BILLING",
    "AUDIT",
    "EMERGENCY"
]

# Check if role is allowed to use the purpose
role_can_use_purpose(role, purpose) {
    purpose in data.role_purposes[role]
}

# Purposes each role can declare
data.role_purposes = {
    "FRONT_DESK": ["REGISTRATION", "EMERGENCY"],
    "NURSE": ["TREATMENT", "EMERGENCY"],
    "DOCTOR": ["TREATMENT", "EMERGENCY"],
    "ADMIN": ["REGISTRATION", "TREATMENT", "BILLING", "AUDIT", "EMERGENCY"]
}

# Check if purpose permits the requested action
purpose_permits_action(purpose, action) {
    action in data.purpose_actions[purpose]
}

# Actions permitted by each purpose
data.purpose_actions = {
    "REGISTRATION": ["CREATE", "READ", "UPDATE"],
    "TREATMENT": ["READ", "UPDATE"],
    "BILLING": ["READ"],
    "AUDIT": ["READ"],
    "EMERGENCY": ["CREATE", "READ", "UPDATE", "DELETE"]
}

# Enhanced logging requirements per purpose
requires_enhanced_logging(purpose) {
    purpose in data.enhanced_logging_purposes
}

data.enhanced_logging_purposes = ["EMERGENCY", "AUDIT"]

# Rate limits per purpose (max records per query)
max_records(purpose) = limit {
    limit := data.purpose_limits[purpose]
}

max_records(purpose) = 1000 {
    not data.purpose_limits[purpose]
}

data.purpose_limits = {
    "BILLING": 100,
    "AUDIT": 500,
    "EMERGENCY": 1000
}

# Deny reasons
deny_reason = reason {
    not allow_with_purpose
    not valid_purpose(input.purpose)
    reason := sprintf("Invalid purpose: %s", [input.purpose])
}

deny_reason = reason {
    not allow_with_purpose
    valid_purpose(input.purpose)
    not role_can_use_purpose(input.user.role, input.purpose)
    reason := sprintf("Role %s cannot use purpose %s", [input.user.role, input.purpose])
}

deny_reason = reason {
    not allow_with_purpose
    valid_purpose(input.purpose)
    role_can_use_purpose(input.user.role, input.purpose)
    not purpose_permits_action(input.purpose, input.action)
    reason := sprintf("Purpose %s does not permit action %s", [input.purpose, input.action])
}

# Decision output
decision = {
    "allowed": allow_with_purpose,
    "reason": deny_reason,
    "purpose": input.purpose,
    "action": input.action,
    "enhanced_logging": requires_enhanced_logging(input.purpose),
    "max_records": max_records(input.purpose)
}
