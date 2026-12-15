package com.example.evaluation.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.example.evaluation.dto.Dtos.AssignmentView;
import com.example.evaluation.dto.Dtos.EvaluationView;
import com.example.evaluation.model.Assignment;
import com.example.evaluation.model.Evaluation;
import com.example.evaluation.model.Submission;
import com.example.evaluation.model.User;
import com.example.evaluation.repository.SubmissionRepository;
import com.example.evaluation.repository.UserRepository;

/** Builds API views and fills in evaluator names / submission details with two batched lookups. */
@Component
public class ViewMapper {

    private final UserRepository users;
    private final SubmissionRepository submissions;

    public ViewMapper(UserRepository users, SubmissionRepository submissions) {
        this.users = users;
        this.submissions = submissions;
    }

    private record Lookup(Map<String, User> users, Map<String, Submission> submissions) {}

    private Lookup lookup(Collection<String> userIds, Collection<String> submissionIds) {
        Set<String> uIds = new HashSet<>();
        for (String id : userIds) if (id != null) uIds.add(id);
        Set<String> sIds = new HashSet<>();
        for (String id : submissionIds) if (id != null) sIds.add(id);

        Map<String, User> u = new HashMap<>();
        if (!uIds.isEmpty()) users.findAllById(uIds).forEach(x -> u.put(x.id(), x));
        Map<String, Submission> s = new HashMap<>();
        if (!sIds.isEmpty()) submissions.findAllById(sIds).forEach(x -> s.put(x.id(), x));
        return new Lookup(u, s);
    }

    // ---------- assignments ----------
    public List<AssignmentView> assignments(List<Assignment> list) {
        Lookup l = lookup(
                list.stream().map(Assignment::evaluatorId).filter(Objects::nonNull).toList(),
                list.stream().map(Assignment::submissionId).filter(Objects::nonNull).toList());
        return list.stream()
                .sorted(Comparator.comparing(Assignment::assignedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(a -> assignment(a, l))
                .toList();
    }

    public AssignmentView assignment(Assignment a) {
        return assignments(List.of(a)).get(0);
    }

    private AssignmentView assignment(Assignment a, Lookup l) {
        User ev = l.users().get(a.evaluatorId());
        Submission s = l.submissions().get(a.submissionId());
        return new AssignmentView(
                a.id(),
                a.submissionId(),
                s == null ? null : s.title(),
                s == null ? null : s.description(),
                s == null ? null : s.candidateName(),
                a.evaluatorId(),
                ev == null ? null : ev.name(),
                a.assignedBy(),
                a.status(),
                a.assignedAt(),
                a.completedAt());
    }

    // ---------- evaluations ----------
    public List<EvaluationView> evaluations(List<Evaluation> list) {
        Lookup l = lookup(
                list.stream().map(Evaluation::evaluatorId).filter(Objects::nonNull).toList(),
                list.stream().map(Evaluation::submissionId).filter(Objects::nonNull).toList());
        return list.stream()
                .sorted(Comparator.comparing(Evaluation::submittedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(e -> evaluation(e, l))
                .toList();
    }

    public EvaluationView evaluation(Evaluation e) {
        return evaluations(List.of(e)).get(0);
    }

    private EvaluationView evaluation(Evaluation e, Lookup l) {
        User ev = l.users().get(e.evaluatorId());
        Submission s = l.submissions().get(e.submissionId());
        return new EvaluationView(
                e.id(),
                e.assignmentId(),
                e.submissionId(),
                s == null ? null : s.title(),
                s == null ? null : s.candidateName(),
                e.evaluatorId(),
                ev == null ? null : ev.name(),
                e.score(),
                e.maxScore(),
                e.remarks(),
                e.status(),
                e.submittedAt());
    }
}
