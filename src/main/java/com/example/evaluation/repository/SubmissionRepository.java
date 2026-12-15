
package com.example.evaluation.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.example.evaluation.model.Submission;

public interface SubmissionRepository extends MongoRepository<Submission, String> {
}
