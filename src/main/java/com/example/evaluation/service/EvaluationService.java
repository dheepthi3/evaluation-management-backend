package com.example.evaluation.service;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.evaluation.dto.Dtos.CreateEvaluationRequest;
import com.example.evaluation.dto.Dtos.EvaluationView;
import com.example.evaluation.exception.ApiException;
import com.example.evaluation.model.Assignment;
import com.example.evaluation.model.Evaluation;
import com.example.evaluation.repository.EvaluationRepository;

/**
 * SCORE FINALITY
 *  1. claim():  atomic findAndModify  {_id, evaluatorId = caller, status = ASSIGNED} -> COMPLETED.
 *               Only one request can ever win this, even under concurrency.
 *  2. save():   unique index on evaluations.assignmentId is a second, database-level guard.
 *  3. There is no update or delete operation for evaluations anywhere in the API.
 * Works on a standalone MongoDB (no replica set / transactions required).
 */
@Service
public class EvaluationService {

    private static final int DEFAULT_MAX_SCORE = 100;

    private final EvaluationRepository evaluations;
    private final AssignmentService assignments;
    private final ViewMapper mapper;

    public EvaluationService(EvaluationRepository evaluations,
                             AssignmentService assignments,
                             ViewMapper mapper) {
        this.evaluations = evaluations;
        this.assignments = assignments;
        this.mapper = mapper;
    }

    public EvaluationView create(CreateEvaluationRequest request, String evaluatorId) {
        int maxScore = request.maxScore() == null ? DEFAULT_MAX_SCORE : request.maxScore();
        if (request.score() > maxScore) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Score cannot exceed the maximum score");
        }

        Assignment claimed = assignments.claim(request.assignmentId(), evaluatorId);

        Evaluation saved;
        try {
            saved = evaluations.save(new Evaluation(
                    null,
                    claimed.id(),
                    claimed.submissionId(),
                    evaluatorId,
                    request.score(),
                    maxScore,
                    request.remarks().trim(),
                    "SUBMITTED",
                    Instant.now()));
        } catch (DuplicateKeyException ex) {
            // An evaluation for this assignment already exists: it stays final, assignment stays COMPLETED.
            throw new ApiException(HttpStatus.CONFLICT, "Evaluation already submitted and is final");
        } catch (RuntimeException ex) {
            assignments.release(claimed.id());
            throw ex;
        }
        return mapper.evaluation(saved);
    }

    public List<EvaluationView> listMine(String evaluatorId) {
        return mapper.evaluations(evaluations.findByEvaluatorId(evaluatorId));
    }

    public List<EvaluationView> listAll() {
        return mapper.evaluations(evaluations.findAll());
    }

    /** Admin can read any evaluation; an evaluator only their own (404 otherwise). */
    public EvaluationView get(String id, String callerId, boolean admin) {
        Evaluation e = evaluations.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Evaluation not found"));
        if (!admin && !callerId.equals(e.evaluatorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Evaluation not found");
        }
        return mapper.evaluation(e);
    }
}
