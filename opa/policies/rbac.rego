# Role-Based Access Control Policy
# Defines role hierarchy and permissions
package rbac

import future.keywords.in

# Check if user has a specific role
has_role(user, role) {
    user.role == role
}

# Check if user has any of the specified roles
has_any_role(user, roles) {
    user.role in roles
}

# Role hierarchy: higher roles inherit lower role permissions
role_hierarchy = {
    "ADMIN": ["ADMIN", "DOCTOR", "NURSE", "FRONT_DESK"],
    "DOCTOR": ["DOCTOR", "NURSE"],
    "NURSE": ["NURSE"],
    "FRONT_DESK": ["FRONT_DESK"]
}

# Check if user's role includes the required role
role_includes(user_role, required_role) {
    required_role in role_hierarchy[user_role]
}

# Define permissions per role
role_permissions = {
    "FRONT_DESK": {
        "patients": ["create", "read", "update"],
        "visits": ["create", "read"],
        "departments": ["read"],
        "doctors": ["read"]
    },
    "NURSE": {
        "patients": ["read"],
        "visits": ["read", "update"],
        "departments": ["read"],
        "doctors": ["read"]
    },
    "DOCTOR": {
        "patients": ["read"],
        "visits": ["read", "update"],
        "departments": ["read"],
        "doctors": ["read"]
    },
    "ADMIN": {
        "patients": ["create", "read", "update", "delete"],
        "visits": ["create", "read", "update", "delete"],
        "departments": ["create", "read", "update", "delete"],
        "doctors": ["create", "read", "update", "delete"],
        "users": ["create", "read", "update", "delete"],
        "audit_logs": ["read"]
    }
}

# Check if role has permission on resource
has_permission(role, resource, action) {
    action in role_permissions[role][resource]
}

# Check if user can perform action on resource
can_access(user, resource, action) {
    has_permission(user.role, resource, action)
}

# Get all allowed actions for a user on a resource
allowed_actions[action] {
    action := role_permissions[input.user.role][input.resource][_]
}

# Row-level security: generate predicates for database queries
row_filter = predicate {
    input.user.role == "ADMIN"
    predicate := "1=1"  # No filter for admin
}

row_filter = predicate {
    input.user.role != "ADMIN"
    input.resource == "users"
    predicate := sprintf("id = '%s'", [input.user.id])  # Users can only see themselves
}

row_filter = predicate {
    input.user.role != "ADMIN"
    input.resource != "users"
    predicate := "1=1"  # Other resources have no row filter by default
}

# Decision output for logging
decision = {
    "user_id": input.user.id,
    "role": input.user.role,
    "resource": input.resource,
    "action": input.action,
    "allowed": can_access(input.user, input.resource, input.action),
    "row_filter": row_filter
}
