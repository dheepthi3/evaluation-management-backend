package com.example.evaluation.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.evaluation.dto.Dtos.AssignmentView;
import com.example.evaluation.dto.Dtos.CreateAssignmentRequest;
import com.example.evaluation.dto.Dtos.CreateSubmissionRequest;
import com.example.evaluation.dto.Dtos.EvaluationView;
import com.example.evaluation.dto.Dtos.ReassignRequest;
import com.example.evaluation.dto.Dtos.SubmissionView;
import com.example.evaluation.dto.Dtos.UserView;
import com.example.evaluation.service.AssignmentService;
import com.example.evaluation.service.EvaluationService;
import com.example.evaluation.service.SubmissionService;
import com.example.evaluation.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final SubmissionService submissionService;
    private final AssignmentService assignmentService;
    private final EvaluationService evaluationService;

    public AdminController(UserService userService,
                           SubmissionService submissionService,
                           AssignmentService assignmentService,
                           EvaluationService evaluationService) {
        this.userService = userService;
        this.submissionService = submissionService;
        this.assignmentService = assignmentService;
        this.evaluationService = evaluationService;
    }

    // ----- evaluators -----
    @GetMapping("/evaluators")
    public List<UserView> evaluators() {
        return userService.listEvaluators();
    }

    // ----- submissions -----
    @PostMapping("/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionView createSubmission(@Valid @RequestBody CreateSubmissionRequest request,
                                           Authentication auth) {
        return submissionService.create(request, auth.getName());
    }

    @GetMapping("/submissions")
    public List<SubmissionView> submissions() {
        return submissionService.listAll();
    }

    @GetMapping("/submissions/{id}")
    public SubmissionView submission(@PathVariable String id) {
        return submissionService.get(id);
    }

    // ----- assignments -----
    @PostMapping("/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentView createAssignment(@Valid @RequestBody CreateAssignmentRequest request,
                                           Authentication auth) {
        return assignmentService.create(request, auth.getName());
    }

    @GetMapping("/assignments")
    public List<AssignmentView> assignments() {
        return assignmentService.listAll();
    }

    @PutMapping("/assignments/{id}")
    public AssignmentView reassign(@PathVariable String id, @Valid @RequestBody ReassignRequest request) {
        return assignmentService.reassign(id, request.evaluatorId());
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAssignment(@PathVariable String id) {
        assignmentService.delete(id);
    }

    // ----- evaluations (read-only) -----
    @GetMapping("/evaluations")
    public List<EvaluationView> evaluations() {
        return evaluationService.listAll();
    }

    @GetMapping("/evaluations/{id}")
    public EvaluationView evaluation(@PathVariable String id, Authentication auth) {
        return evaluationService.get(id, auth.getName(), true);
    }
}
