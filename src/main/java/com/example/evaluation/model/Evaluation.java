
package com.example.evaluation.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("evaluations")
public record Evaluation(
        @Id String id,
        @Indexed(unique = true, sparse = true) String assignmentId,
        @Indexed String submissionId,
        String evaluatorId,
        Integer score,
        Integer maxScore,
        String remarks,
        String status,
        Instant submittedAt) {
}
