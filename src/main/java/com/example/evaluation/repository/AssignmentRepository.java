
package com.example.evaluation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.example.evaluation.model.Assignment;

public interface AssignmentRepository extends MongoRepository<Assignment, String> {

    List<Assignment> findByEvaluatorId(String evaluatorId);

    List<Assignment> findByStatus(Assignment.Status status);

    Optional<Assignment> findBySubmissionIdAndEvaluatorId(
            String submissionId,
            String evaluatorId
    );

    boolean existsBySubmissionIdAndEvaluatorId(
            String submissionId,
            String evaluatorId
    );
}
