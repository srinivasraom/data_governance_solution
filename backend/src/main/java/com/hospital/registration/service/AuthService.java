package com.hospital.registration.service;

import com.hospital.registration.dto.LoginRequest;
import com.hospital.registration.dto.LoginResponse;
import com.hospital.registration.dto.UserInfo;
import com.hospital.registration.exception.AuthenticationException;
import com.hospital.registration.model.User;
import com.hospital.registration.repository.UserRepository;
import com.hospital.registration.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static final int LOCKOUT_DURATION_MINUTES = 5;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> {
                    logger.warn("Login attempt with unknown username: {}", request.getUsername());
                    return new AuthenticationException("Invalid credentials");
                });

        // Check if account is locked
        if (user.isAccountLocked()) {
            logger.warn("Login attempt on locked account: {}", user.getUsername());
            throw new AuthenticationException("Account is temporarily locked. Please try again later.");
        }

        // Check if account is active
        if (!user.getActive()) {
            logger.warn("Login attempt on inactive account: {}", user.getUsername());
            throw new AuthenticationException("Account is inactive");
        }

        // Validate password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            handleFailedLogin(user);
            throw new AuthenticationException("Invalid credentials");
        }

        // Success - reset failed attempts and update last login
        userRepository.updateLoginSuccess(user.getId(), LocalDateTime.now());

        String token = tokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole());
        long expiresIn = tokenProvider.getExpirationMs() / 1000;

        logger.info("Successful login for user: {}", user.getUsername());

        return new LoginResponse(token, expiresIn, UserInfo.from(user));
    }

    private void handleFailedLogin(User user) {
        int newAttempts = user.getFailedLoginAttempts() + 1;
        userRepository.incrementFailedLoginAttempts(user.getId());

        if (newAttempts >= MAX_FAILED_ATTEMPTS) {
            LocalDateTime lockUntil = LocalDateTime.now().plusMinutes(LOCKOUT_DURATION_MINUTES);
            userRepository.lockAccount(user.getId(), lockUntil);
            logger.warn("Account locked due to {} failed attempts: {}", newAttempts, user.getUsername());
        } else {
            logger.warn("Failed login attempt {} of {} for user: {}",
                    newAttempts, MAX_FAILED_ATTEMPTS, user.getUsername());
        }
    }

    @Transactional
    public void unlockAccount(String username) {
        userRepository.findByUsername(username)
                .ifPresent(user -> userRepository.unlockAccount(user.getId()));
    }
}
