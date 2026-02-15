# Authorization Policy - API Gateway Level
# Prevents authenticated users from performing unauthorized actions
package api

import future.keywords.in

default allow_request = false

# Allow request if user is authenticated and has permission for the action
allow_request {
    input.user.authenticated == true
    has_permission(input.user.role, input.method, input.path)
}

# Permission mapping: role -> method -> path patterns
has_permission(role, method, path) {
    permission := data.permissions[role][_]
    permission.method == method
    glob.match(permission.path, ["/"], path)
}

# FRONT_DESK role permissions
data.permissions.FRONT_DESK = [
    {"method": "GET", "path": "/api/patients*"},
    {"method": "POST", "path": "/api/patients"},
    {"method": "PUT", "path": "/api/patients/*"},
    {"method": "GET", "path": "/api/patients/*/visits"},
    {"method": "POST", "path": "/api/patients/*/visits"},
    {"method": "GET", "path": "/api/departments"},
    {"method": "GET", "path": "/api/doctors"},
    {"method": "GET", "path": "/api/auth/me"},
    {"method": "POST", "path": "/api/auth/logout"}
]

# NURSE role permissions
data.permissions.NURSE = [
    {"method": "GET", "path": "/api/patients*"},
    {"method": "GET", "path": "/api/patients/*/visits"},
    {"method": "PUT", "path": "/api/patients/*/visits/*"},
    {"method": "GET", "path": "/api/departments"},
    {"method": "GET", "path": "/api/doctors"},
    {"method": "GET", "path": "/api/auth/me"},
    {"method": "POST", "path": "/api/auth/logout"}
]

# DOCTOR role permissions
data.permissions.DOCTOR = [
    {"method": "GET", "path": "/api/patients*"},
    {"method": "GET", "path": "/api/patients/*/visits"},
    {"method": "PUT", "path": "/api/patients/*/visits/*"},
    {"method": "GET", "path": "/api/departments"},
    {"method": "GET", "path": "/api/doctors"},
    {"method": "GET", "path": "/api/auth/me"},
    {"method": "POST", "path": "/api/auth/logout"}
]

# ADMIN role permissions (full access)
data.permissions.ADMIN = [
    {"method": "*", "path": "/api/*"}
]

# Deny reason for logging
deny_reason = reason {
    not allow_request
    reason := sprintf("User with role %s is not permitted to %s %s", [input.user.role, input.method, input.path])
}

# Audit decision
decision = {
    "allowed": allow_request,
    "reason": deny_reason,
    "user_id": input.user.id,
    "role": input.user.role,
    "action": sprintf("%s %s", [input.method, input.path])
}
