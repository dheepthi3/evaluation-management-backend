package com.example.evaluation.dto;

import java.time.Instant;

import com.example.evaluation.model.Assignment;
import com.example.evaluation.model.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class Dtos {

    private Dtos() {}

    // ---------- Auth ----------
    /** role is optional (defaults to EVALUATOR). adminKey is only needed if ADMIN_REGISTRATION_KEY is set. */
    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            User.Role role,
            String adminKey) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record AuthResponse(
            String token,
            String id,
            String name,
            String email,
            User.Role role) {}

    public record UserView(
            String id,
            String name,
            String email) {}

    // ---------- Submissions ----------
    public record CreateSubmissionRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @NotBlank @Size(max = 100) String candidateName) {}

    public record SubmissionView(
            String id,
            String title,
            String description,
            String candidateName,
            String createdBy,
            Instant createdAt) {}

    // ---------- Assignments ----------
    public record CreateAssignmentRequest(
            @NotBlank String submissionId,
            @NotBlank String evaluatorId) {}

    public record ReassignRequest(
            @NotBlank String evaluatorId) {}

    public record AssignmentView(
            String id,
            String submissionId,
            String submissionTitle,
            String submissionDescription,
            String candidateName,
            String evaluatorId,
            String evaluatorName,
            String assignedBy,
            Assignment.Status status,
            Instant assignedAt,
            Instant completedAt) {}

    // ---------- Evaluations ----------
    /** maxScore is optional and defaults to 100. */
    public record CreateEvaluationRequest(
            @NotBlank String assignmentId,
            @NotNull @Min(0) Integer score,
            @Min(1) Integer maxScore,
            @NotBlank @Size(max = 2000) String remarks) {}

    public record EvaluationView(
            String id,
            String assignmentId,
            String submissionId,
            String submissionTitle,
            String candidateName,
            String evaluatorId,
            String evaluatorName,
            Integer score,
            Integer maxScore,
            String remarks,
            String status,
            Instant submittedAt) {}
}
