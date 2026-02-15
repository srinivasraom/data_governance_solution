# Authorization Policy - API Gateway Level
# Prevents authenticated users from performing unauthorized actions
package api

import future.keywords.in

default allow_request = false

# Allow request if user is authenticated and has permission for the action
# Uses resource/action format from the Java backend
allow_request {
    input.user.authenticated == true
    has_resource_permission(input.user.role, input.resource, input.action)
}

# ADMIN has full access to all resources and actions
has_resource_permission(role, resource, action) {
    role == "ADMIN"
}

# Permission check for non-admin roles
has_resource_permission(role, resource, action) {
    role != "ADMIN"
    action in data.resource_permissions[role][resource]
}

# Resource permissions by role (using resource/action format)
data.resource_permissions = {
    "FRONT_DESK": {
        "patients": ["CREATE", "READ", "UPDATE"],
        "visits": ["CREATE", "READ"],
        "departments": ["READ"],
        "doctors": ["READ"],
        "compliance": ["READ"]
    },
    "NURSE": {
        "patients": ["READ"],
        "visits": ["READ", "UPDATE"],
        "departments": ["READ"],
        "doctors": ["READ"],
        "compliance": ["READ"]
    },
    "DOCTOR": {
        "patients": ["READ"],
        "visits": ["READ", "UPDATE"],
        "departments": ["READ"],
        "doctors": ["READ"],
        "compliance": ["READ"]
    }
}

# Deny reason for logging
deny_reason = reason {
    not allow_request
    reason := sprintf("User with role %s is not permitted to %s on %s", [input.user.role, input.action, input.resource])
}

# Audit decision
decision = {
    "allowed": allow_request,
    "reason": deny_reason,
    "user_id": input.user.id,
    "role": input.user.role,
    "action": sprintf("%s %s", [input.action, input.resource])
}
