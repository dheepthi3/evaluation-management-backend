
package com.example.evaluation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.example.evaluation.model.Evaluation;

public interface EvaluationRepository extends MongoRepository<Evaluation, String> {

    Optional<Evaluation> findByAssignmentId(String assignmentId);

    List<Evaluation> findByEvaluatorId(String evaluatorId);

    List<Evaluation> findBySubmissionId(String submissionId);

    boolean existsByAssignmentId(String assignmentId);
}
