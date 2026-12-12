package com.example.evaluation.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** One assignment. Becomes final (status SUBMITTED) once the evaluator submits it. */
@Document("evaluations")
public record Evaluation(
        @Id String id,
        String title,
        String description,
        String evaluatorId,
        Integer score,
        String remarks,
        Status status,
        Instant createdAt,
        Instant submittedAt) {

    public enum Status { PENDING, SUBMITTED }
}
