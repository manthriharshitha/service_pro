package com.localserviceprovider.backend.controller;

import com.localserviceprovider.backend.dto.AuthRequest;
import com.localserviceprovider.backend.dto.AuthResponse;
import com.localserviceprovider.backend.dto.PasswordResetRequestCreateRequest;
import com.localserviceprovider.backend.dto.RegisterRequest;
import com.localserviceprovider.backend.model.PasswordResetRequest;
import com.localserviceprovider.backend.model.PasswordResetRequestStatus;
import com.localserviceprovider.backend.model.Role;
import com.localserviceprovider.backend.model.User;
import com.localserviceprovider.backend.model.UserStatus;
import com.localserviceprovider.backend.repository.PasswordResetRequestRepository;
import com.localserviceprovider.backend.repository.UserRepository;
import com.localserviceprovider.backend.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordResetRequestRepository passwordResetRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository,
                          PasswordResetRequestRepository passwordResetRequestRepository,
                          PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager,
                          JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordResetRequestRepository = passwordResetRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (normalizedEmail == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required"));
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email already registered"));
        }

        Role role = request.getRole() == null ? Role.USER : request.getRole();
        // TEMPORARY: Allow admin registration for testing
        // if (role == Role.ADMIN) {
        //     return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Cannot self-register as ADMIN"));
        // }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setRegistrationDate(LocalDateTime.now());
        userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Registration successful"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (normalizedEmail == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid email or password"));
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword()));
        } catch (BadCredentialsException | DisabledException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid email or password"));
        }

        User user = (User) authentication.getPrincipal();
        String token = jwtUtil.generateToken(user, user.getRole().name());

        return ResponseEntity.ok(new AuthResponse(token, user.getRole().name()));
    }

    @PostMapping("/password-reset-request")
    public ResponseEntity<?> createPasswordResetRequest(@RequestBody PasswordResetRequestCreateRequest request) {
        String normalizedEmail = normalizeEmail(request == null ? null : request.getEmail());
        if (normalizedEmail == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required"));
        }

        Optional<User> optionalUser = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
            boolean hasPending = passwordResetRequestRepository
                    .findFirstByUserAndStatusOrderByRequestedAtDesc(user, PasswordResetRequestStatus.PENDING)
                    .isPresent();

            if (!hasPending) {
                PasswordResetRequest resetRequest = new PasswordResetRequest();
                resetRequest.setUser(user);
                resetRequest.setStatus(PasswordResetRequestStatus.PENDING);
                resetRequest.setRequestedAt(LocalDateTime.now());
                resetRequest.setReason(sanitizeReason(request == null ? null : request.getReason()));
                passwordResetRequestRepository.save(resetRequest);
            }
        }

        // Keep this message generic to avoid exposing whether an email exists.
        return ResponseEntity.ok(Map.of("message", "If the account exists, a reset request has been recorded."));
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }

    private String sanitizeReason(String reason) {
        if (reason == null) {
            return null;
        }
        String trimmed = reason.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
