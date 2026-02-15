# Data Catalog Access Policy
# Controls which datasets users can access based on role and purpose
package catalog

import future.keywords.in

default allow_dataset_access = false

# Allow dataset access if role has permission and purpose is valid
allow_dataset_access {
    input.user.authenticated == true
    role_has_dataset_access(input.user.role, input.dataset_id)
    purpose_allows_action(input.purpose, input.action)
    dataset_allows_purpose(input.dataset_id, input.purpose)
}

# Check if role can access the dataset
role_has_dataset_access(role, dataset_id) {
    role == "ADMIN"
}

role_has_dataset_access(role, dataset_id) {
    dataset_id in data.role_datasets[role]
}

# Dataset permissions by role
data.role_datasets = {
    "FRONT_DESK": ["DS-001", "DS-002", "DS-004", "DS-005"],
    "NURSE": ["DS-001", "DS-002", "DS-004", "DS-005"],
    "DOCTOR": ["DS-001", "DS-002", "DS-004", "DS-005"],
    "ADMIN": ["DS-001", "DS-002", "DS-003", "DS-004", "DS-005", "DS-006"]
}

# Check if purpose allows the requested action
purpose_allows_action(purpose, action) {
    action in data.purpose_actions[purpose]
}

# Actions allowed per purpose
data.purpose_actions = {
    "REGISTRATION": ["CREATE", "READ", "UPDATE"],
    "TREATMENT": ["READ", "UPDATE"],
    "BILLING": ["READ"],
    "AUDIT": ["READ"],
    "EMERGENCY": ["CREATE", "READ", "UPDATE", "DELETE"]
}

# Check if dataset allows the declared purpose
dataset_allows_purpose(dataset_id, purpose) {
    purpose in data.dataset_purposes[dataset_id]
}

# Purposes allowed per dataset
data.dataset_purposes = {
    "DS-001": ["REGISTRATION", "TREATMENT", "BILLING", "EMERGENCY"],
    "DS-002": ["REGISTRATION", "TREATMENT", "EMERGENCY"],
    "DS-003": ["AUDIT"],
    "DS-004": ["REGISTRATION", "TREATMENT", "BILLING"],
    "DS-005": ["REGISTRATION", "TREATMENT"],
    "DS-006": ["AUDIT"]
}

# All known datasets
all_datasets = ["DS-001", "DS-002", "DS-003", "DS-004", "DS-005", "DS-006"]

# Get allowed datasets for a user
allowed_datasets[dataset_id] {
    dataset_id := all_datasets[_]
    role_has_dataset_access(input.user.role, dataset_id)
}

# Deny reason
deny_reason = reason {
    not allow_dataset_access
    not role_has_dataset_access(input.user.role, input.dataset_id)
    reason := sprintf("Role %s cannot access dataset %s", [input.user.role, input.dataset_id])
}

deny_reason = reason {
    not allow_dataset_access
    role_has_dataset_access(input.user.role, input.dataset_id)
    not purpose_allows_action(input.purpose, input.action)
    reason := sprintf("Purpose %s does not allow action %s", [input.purpose, input.action])
}

deny_reason = reason {
    not allow_dataset_access
    role_has_dataset_access(input.user.role, input.dataset_id)
    purpose_allows_action(input.purpose, input.action)
    not dataset_allows_purpose(input.dataset_id, input.purpose)
    reason := sprintf("Dataset %s does not permit purpose %s", [input.dataset_id, input.purpose])
}
