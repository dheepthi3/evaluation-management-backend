package com.example.evaluation.repository;

import com.example.evaluation.model.Evaluation;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface EvaluationRepository extends MongoRepository<Evaluation, String> {
    List<Evaluation> findByEvaluatorId(String evaluatorId);
}
