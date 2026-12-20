package com.example.evaluation.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.evaluation.dto.Dtos.CreateSubmissionRequest;
import com.example.evaluation.dto.Dtos.SubmissionView;
import com.example.evaluation.exception.ApiException;
import com.example.evaluation.model.Submission;
import com.example.evaluation.repository.SubmissionRepository;

@Service
public class SubmissionService {

    private final SubmissionRepository submissions;

    public SubmissionService(SubmissionRepository submissions) {
        this.submissions = submissions;
    }

    public SubmissionView create(CreateSubmissionRequest request, String adminId) {
        String description = request.description() == null ? null : request.description().trim();
        Submission saved = submissions.save(new Submission(
                null,
                request.title().trim(),
                description,
                request.candidateName().trim(),
                adminId,
                Instant.now()));
        return toView(saved);
    }

    public List<SubmissionView> listAll() {
        return submissions.findAll().stream()
                .sorted(Comparator.comparing(Submission::createdAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toView)
                .toList();
    }

    public SubmissionView get(String id) {
        return toView(submissions.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submission not found")));
    }

    private SubmissionView toView(Submission s) {
        return new SubmissionView(
                s.id(), s.title(), s.description(), s.candidateName(), s.createdBy(), s.createdAt());
    }
}
