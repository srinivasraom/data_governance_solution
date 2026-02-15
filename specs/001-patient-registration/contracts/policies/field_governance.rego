# Field-Level Governance Policy
# Controls which fields users can view based on purpose and sensitivity
package field

import future.keywords.in

# Get visible fields for a dataset based on user and purpose
visible_fields[field] {
    input.user.authenticated == true
    field := data.dataset_fields[input.dataset_id][_]
    field_is_visible(input.user.role, input.purpose, field)
}

# Field is visible if it's not sensitive
field_is_visible(role, purpose, field) {
    not data.sensitive_fields[input.dataset_id][field.name]
}

# Field is visible if user has purpose that allows it
field_is_visible(role, purpose, field) {
    data.sensitive_fields[input.dataset_id][field.name]
    purpose in field.allowed_purposes
}

# Admin can see all fields
field_is_visible(role, purpose, field) {
    role == "ADMIN"
}

# Emergency purpose can see all fields
field_is_visible(role, purpose, field) {
    purpose == "EMERGENCY"
}

# Dataset field definitions (DS-001: patients)
data.dataset_fields["DS-001"] = [
    {"name": "id", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "patient_id", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "full_name", "sensitivity": "HIGH", "allowed_purposes": ["REGISTRATION", "TREATMENT", "EMERGENCY"]},
    {"name": "date_of_birth", "sensitivity": "HIGH", "allowed_purposes": ["REGISTRATION", "TREATMENT", "EMERGENCY"]},
    {"name": "gender", "sensitivity": "MEDIUM", "allowed_purposes": ["REGISTRATION", "TREATMENT"]},
    {"name": "phone", "sensitivity": "HIGH", "allowed_purposes": ["REGISTRATION", "TREATMENT", "EMERGENCY"]},
    {"name": "email", "sensitivity": "MEDIUM", "allowed_purposes": ["REGISTRATION", "BILLING"]},
    {"name": "address", "sensitivity": "HIGH", "allowed_purposes": ["REGISTRATION", "BILLING", "EMERGENCY"]},
    {"name": "emergency_name", "sensitivity": "HIGH", "allowed_purposes": ["REGISTRATION", "TREATMENT", "EMERGENCY"]},
    {"name": "emergency_phone", "sensitivity": "HIGH", "allowed_purposes": ["REGISTRATION", "TREATMENT", "EMERGENCY"]},
    {"name": "created_at", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "updated_at", "sensitivity": "LOW", "allowed_purposes": ["*"]}
]

# Dataset field definitions (DS-002: visits)
data.dataset_fields["DS-002"] = [
    {"name": "id", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "patient_id", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "visit_date", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "department_id", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "doctor_id", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "notes", "sensitivity": "HIGH", "allowed_purposes": ["TREATMENT", "EMERGENCY"]},
    {"name": "created_at", "sensitivity": "LOW", "allowed_purposes": ["*"]},
    {"name": "updated_at", "sensitivity": "LOW", "allowed_purposes": ["*"]}
]

# Mark sensitive fields
data.sensitive_fields["DS-001"] = {
    "full_name": true,
    "date_of_birth": true,
    "phone": true,
    "email": true,
    "address": true,
    "emergency_name": true,
    "emergency_phone": true
}

data.sensitive_fields["DS-002"] = {
    "notes": true
}

# Generate field mask for response filtering
filter_response = {
    "visible_fields": visible_field_names,
    "masked_fields": masked_field_names,
    "mask_patterns": mask_patterns
}

visible_field_names[name] {
    field := visible_fields[_]
    name := field.name
}

masked_field_names[name] {
    field := data.dataset_fields[input.dataset_id][_]
    not field_is_visible(input.user.role, input.purpose, field)
    name := field.name
}

# Mask patterns for sensitive fields
mask_patterns = {
    "full_name": "***",
    "date_of_birth": "****-**-**",
    "phone": "***-***-****",
    "email": "***@***",
    "address": "***",
    "emergency_name": "***",
    "emergency_phone": "***-***-****",
    "notes": "[REDACTED]"
}
