package com.hospital.registration.dto;

import com.hospital.registration.model.Role;
import com.hospital.registration.model.User;

import java.util.UUID;

public class UserInfo {

    private UUID id;
    private String username;
    private String fullName;
    private Role role;

    public UserInfo() {}

    public UserInfo(UUID id, String username, String fullName, Role role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }

    public static UserInfo from(User user) {
        return new UserInfo(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole()
        );
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
