package com.hospital.registration.controller;

import com.hospital.registration.dto.LoginRequest;
import com.hospital.registration.dto.LoginResponse;
import com.hospital.registration.dto.UserInfo;
import com.hospital.registration.security.UserPrincipal;
import com.hospital.registration.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        // JWT is stateless, client should discard the token
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserInfo> getCurrentUser(@AuthenticationPrincipal UserPrincipal principal) {
        UserInfo userInfo = new UserInfo(
                principal.getId(),
                principal.getUsername(),
                principal.getUsername(), // We don't have fullName in principal, use username
                principal.getRole()
        );
        return ResponseEntity.ok(userInfo);
    }
}
