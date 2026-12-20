
package com.example.evaluation.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("submissions")
public record Submission(
        @Id String id,
        String title,
        String description,
        String candidateName,
        String createdBy,
        Instant createdAt) {
}
