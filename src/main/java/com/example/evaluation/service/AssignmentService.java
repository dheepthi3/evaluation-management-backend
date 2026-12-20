package com.example.evaluation.service;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.evaluation.dto.Dtos.AssignmentView;
import com.example.evaluation.dto.Dtos.CreateAssignmentRequest;
import com.example.evaluation.exception.ApiException;
import com.example.evaluation.model.Assignment;
import com.example.evaluation.model.User;
import com.example.evaluation.repository.AssignmentRepository;
import com.example.evaluation.repository.SubmissionRepository;
import com.example.evaluation.repository.UserRepository;

/**
 * Every state change here is a single atomic Mongo operation filtered on status = ASSIGNED,
 * so a COMPLETED assignment can never be reassigned, deleted or claimed again.
 */
@Service
public class AssignmentService {

    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final UserRepository users;
    private final MongoTemplate mongo;
    private final ViewMapper mapper;

    public AssignmentService(AssignmentRepository assignments,
                             SubmissionRepository submissions,
                             UserRepository users,
                             MongoTemplate mongo,
                             ViewMapper mapper) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.users = users;
        this.mongo = mongo;
        this.mapper = mapper;
    }

    // ---------- admin ----------
    public AssignmentView create(CreateAssignmentRequest request, String adminId) {
        if (!submissions.existsById(request.submissionId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Submission not found");
        }
        requireEvaluator(request.evaluatorId());

        if (assignments.existsBySubmissionIdAndEvaluatorId(request.submissionId(), request.evaluatorId())) {
            throw new ApiException(HttpStatus.CONFLICT, "This evaluator is already assigned to this submission");
        }

        try {
            Assignment saved = assignments.save(new Assignment(
                    null,
                    request.submissionId(),
                    request.evaluatorId(),
                    adminId,
                    Assignment.Status.ASSIGNED,
                    Instant.now(),
                    null));
            return mapper.assignment(saved);
        } catch (DuplicateKeyException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "This evaluator is already assigned to this submission");
        }
    }

    public List<AssignmentView> listAll() {
        return mapper.assignments(assignments.findAll());
    }

    /** Reassign to another evaluator. Only while the assignment is still ASSIGNED. */
    public AssignmentView reassign(String id, String newEvaluatorId) {
        requireEvaluator(newEvaluatorId);

        Query q = new Query(Criteria.where("_id").is(id).and("status").is(Assignment.Status.ASSIGNED));
        Update u = new Update().set("evaluatorId", newEvaluatorId).set("assignedAt", Instant.now());

        Assignment updated;
        try {
            updated = mongo.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), Assignment.class);
        } catch (DuplicateKeyException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "That evaluator is already assigned to this submission");
        }

        if (updated == null) {
            throw notAssignedError(id, "Completed assignments cannot be reassigned");
        }
        return mapper.assignment(updated);
    }

    public void delete(String id) {
        Query q = new Query(Criteria.where("_id").is(id).and("status").is(Assignment.Status.ASSIGNED));
        long deleted = mongo.remove(q, Assignment.class).getDeletedCount();
        if (deleted == 0) {
            throw notAssignedError(id, "Completed assignments cannot be deleted");
        }
    }

    // ---------- evaluator ----------
    public List<AssignmentView> listMine(String evaluatorId) {
        return mapper.assignments(assignments.findByEvaluatorId(evaluatorId));
    }

    public AssignmentView getMine(String id, String evaluatorId) {
        Assignment a = assignments.findById(id)
                .filter(x -> x.evaluatorId().equals(evaluatorId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assignment not found"));
        return mapper.assignment(a);
    }

    // ---------- used by EvaluationService (score finality) ----------
    /**
     * Atomically flips ASSIGNED -> COMPLETED for the caller's own assignment.
     * Exactly one concurrent caller can win; everyone else gets 409 (or 404 if not theirs).
     */
    public Assignment claim(String id, String evaluatorId) {
        Query q = new Query(Criteria.where("_id").is(id)
                .and("evaluatorId").is(evaluatorId)
                .and("status").is(Assignment.Status.ASSIGNED));
        Update u = new Update()
                .set("status", Assignment.Status.COMPLETED)
                .set("completedAt", Instant.now());

        Assignment claimed = mongo.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), Assignment.class);
        if (claimed != null) {
            return claimed;
        }

        Assignment existing = assignments.findById(id)
                .filter(x -> x.evaluatorId().equals(evaluatorId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assignment not found"));
        throw new ApiException(HttpStatus.CONFLICT, "Evaluation already submitted and is final");
    }

    /** Compensation if saving the evaluation fails for a non-duplicate reason. */
    public void release(String id) {
        Query q = new Query(Criteria.where("_id").is(id).and("status").is(Assignment.Status.COMPLETED));
        Update u = new Update().set("status", Assignment.Status.ASSIGNED).unset("completedAt");
        mongo.updateFirst(q, u, Assignment.class);
    }

    // ---------- helpers ----------
    private void requireEvaluator(String evaluatorId) {
        users.findById(evaluatorId)
                .filter(u -> u.role() == User.Role.EVALUATOR)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Evaluator not found"));
    }

    private ApiException notAssignedError(String id, String conflictMessage) {
        if (!assignments.existsById(id)) {
            return new ApiException(HttpStatus.NOT_FOUND, "Assignment not found");
        }
        return new ApiException(HttpStatus.CONFLICT, conflictMessage);
    }
}
