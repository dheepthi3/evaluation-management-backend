package com.example.evaluation.dto;

import com.example.evaluation.model.Evaluation;
import com.example.evaluation.model.User;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, message = "password must be at least 6 characters") String password,
            @NotNull User.Role role) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record AuthResponse(String token, String id, String name, String email, User.Role role) {}

    public record CreateEvaluationRequest(
            @NotBlank String title, String description, @NotBlank String evaluatorId) {}

    public record SubmitRequest(
            @NotNull @Min(0) @Max(100) Integer score, @NotBlank String remarks) {}

    public record ReassignRequest(@NotBlank String evaluatorId) {}

    public record UserView(String id, String name, String email) {}

    public record EvaluationView(
            String id, String title, String description, String evaluatorId, String evaluatorName,
            Evaluation.Status status, Integer score, String remarks, Instant createdAt, Instant submittedAt) {}
}
