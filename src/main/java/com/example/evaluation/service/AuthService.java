package com.example.evaluation.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.evaluation.dto.Dtos.AuthResponse;
import com.example.evaluation.dto.Dtos.LoginRequest;
import com.example.evaluation.dto.Dtos.RegisterRequest;
import com.example.evaluation.exception.ApiException;
import com.example.evaluation.model.User;
import com.example.evaluation.repository.UserRepository;
import com.example.evaluation.security.JwtUtil;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;
    private final String adminKey;

    public AuthService(UserRepository users,
                       PasswordEncoder encoder,
                       JwtUtil jwt,
                       @Value("${app.admin-registration-key:}") String adminKey) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.adminKey = adminKey == null ? "" : adminKey;
    }

    public AuthResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        User.Role role = r.role() == null ? User.Role.EVALUATOR : r.role();

        // Optional hardening: if ADMIN_REGISTRATION_KEY is set, admins must supply it.
        if (role == User.Role.ADMIN && !adminKey.isBlank()) {
            String given = r.adminKey() == null ? "" : r.adminKey();
            boolean ok = MessageDigest.isEqual(
                    adminKey.getBytes(StandardCharsets.UTF_8),
                    given.getBytes(StandardCharsets.UTF_8));
            if (!ok) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Invalid admin registration key");
            }
        }

        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }

        try {
            User saved = users.save(new User(
                    null,
                    r.name().trim(),
                    email,
                    encoder.encode(r.password()),
                    role,
                    Instant.now()));
            return toResponse(saved);
        } catch (DuplicateKeyException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
    }

    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmail(r.email().trim().toLowerCase())
                .filter(x -> encoder.matches(r.password(), x.password()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return toResponse(u);
    }

    private AuthResponse toResponse(User u) {
        return new AuthResponse(jwt.generate(u), u.id(), u.name(), u.email(), u.role());
    }
}
