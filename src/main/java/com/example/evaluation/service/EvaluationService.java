package com.example.evaluation.service;

import com.example.evaluation.dto.Dtos.*;
import com.example.evaluation.exception.ApiException;
import com.example.evaluation.model.Evaluation;
import com.example.evaluation.model.Evaluation.Status;
import com.example.evaluation.model.User;
import com.example.evaluation.repository.EvaluationRepository;
import com.example.evaluation.repository.UserRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class EvaluationService {
    private static final String FINAL_MSG = "Evaluation already submitted and is final; it cannot be modified";

    private final EvaluationRepository repo;
    private final UserRepository users;
    private final MongoTemplate mongo;

    public EvaluationService(EvaluationRepository repo, UserRepository users, MongoTemplate mongo) {
        this.repo = repo;
        this.users = users;
        this.mongo = mongo;
    }

    // ---------- ADMIN ----------

    public EvaluationView create(CreateEvaluationRequest r) {
        requireEvaluator(r.evaluatorId());
        Evaluation e = repo.save(new Evaluation(null, r.title().trim(), r.description(), r.evaluatorId(),
                null, null, Status.PENDING, Instant.now(), null));
        return toViews(List.of(e)).get(0);
    }

    public List<EvaluationView> listAll() {
        return toViews(repo.findAll());
    }

    public List<UserView> evaluators() {
        return users.findByRole(User.Role.EVALUATOR).stream()
                .map(u -> new UserView(u.id(), u.name(), u.email())).toList();
    }

    /** Reassign only while PENDING. The status check is part of the atomic DB update. */
    public EvaluationView reassign(String id, String evaluatorId) {
        requireEvaluator(evaluatorId);
        Query q = Query.query(Criteria.where("_id").is(id).and("status").is(Status.PENDING));
        Evaluation updated = mongo.findAndModify(q, new Update().set("evaluatorId", evaluatorId),
                FindAndModifyOptions.options().returnNew(true), Evaluation.class);
        if (updated == null) throw missingOrFinal(id);
        return toViews(List.of(updated)).get(0);
    }

    /** Delete only while PENDING; submitted evaluations are permanent records. */
    public void delete(String id) {
        Query q = Query.query(Criteria.where("_id").is(id).and("status").is(Status.PENDING));
        if (mongo.findAndRemove(q, Evaluation.class) == null) throw missingOrFinal(id);
    }

    // ---------- EVALUATOR ----------

    public List<EvaluationView> listMine(String evaluatorId) {
        return toViews(repo.findByEvaluatorId(evaluatorId));
    }

    /**
     * Score finality: one atomic conditional update (status must still be PENDING and the
     * caller must own it). A second submit, even a concurrent one, matches nothing -> 409.
     */
    public EvaluationView submit(String id, String evaluatorId, SubmitRequest r) {
        Query q = Query.query(Criteria.where("_id").is(id)
                .and("evaluatorId").is(evaluatorId)
                .and("status").is(Status.PENDING));
        Update u = new Update()
                .set("score", r.score())
                .set("remarks", r.remarks().trim())
                .set("status", Status.SUBMITTED)
                .set("submittedAt", Instant.now());
        Evaluation updated = mongo.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), Evaluation.class);
        if (updated == null) {
            Evaluation e = repo.findById(id).orElse(null);
            if (e == null || !e.evaluatorId().equals(evaluatorId)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Evaluation not found");
            }
            throw new ApiException(HttpStatus.CONFLICT, FINAL_MSG);
        }
        return toViews(List.of(updated)).get(0);
    }

    // ---------- BOTH ----------

    public EvaluationView get(String id, String userId, boolean isAdmin) {
        Evaluation e = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Evaluation not found"));
        if (!isAdmin && !e.evaluatorId().equals(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Evaluation not found");
        }
        return toViews(List.of(e)).get(0);
    }

    // ---------- helpers ----------

    private void requireEvaluator(String id) {
        users.findById(id).filter(u -> u.role() == User.Role.EVALUATOR)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Evaluator not found"));
    }

    private ApiException missingOrFinal(String id) {
        return repo.existsById(id)
                ? new ApiException(HttpStatus.CONFLICT, FINAL_MSG)
                : new ApiException(HttpStatus.NOT_FOUND, "Evaluation not found");
    }

    private List<EvaluationView> toViews(List<Evaluation> list) {
        Set<String> ids = list.stream().map(Evaluation::evaluatorId).collect(Collectors.toSet());
        Map<String, String> names = new HashMap<>();
        users.findAllById(ids).forEach(u -> names.put(u.id(), u.name()));
        return list.stream().map(e -> new EvaluationView(e.id(), e.title(), e.description(), e.evaluatorId(),
                names.getOrDefault(e.evaluatorId(), "Unknown"), e.status(), e.score(), e.remarks(),
                e.createdAt(), e.submittedAt())).toList();
    }
}
