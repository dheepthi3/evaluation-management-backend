
package com.example.evaluation.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("assignments")
@CompoundIndex(
    name = "submission_evaluator_unique",
    def = "{'submissionId': 1, 'evaluatorId': 1}",
    unique = true
)
public record Assignment(
        @Id String id,
        String submissionId,
        @Indexed String evaluatorId,
        String assignedBy,
        Status status,
        Instant assignedAt,
        Instant completedAt) {

    public enum Status {
        ASSIGNED,
        COMPLETED
    }
}
