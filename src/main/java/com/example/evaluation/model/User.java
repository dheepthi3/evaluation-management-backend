
package com.example.evaluation.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("users")
public record User(
        @Id String id,
        String name,
        @Indexed(unique = true) String email,
        String password,
        Role role,
        Instant createdAt) {

    public enum Role {
        EVALUATOR,
        ADMIN
    }
}
