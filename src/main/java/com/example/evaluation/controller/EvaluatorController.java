package com.example.evaluation.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.evaluation.dto.Dtos.AssignmentView;
import com.example.evaluation.dto.Dtos.CreateEvaluationRequest;
import com.example.evaluation.dto.Dtos.EvaluationView;
import com.example.evaluation.service.AssignmentService;
import com.example.evaluation.service.EvaluationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class EvaluatorController {

    private final AssignmentService assignmentService;
    private final EvaluationService evaluationService;

    public EvaluatorController(AssignmentService assignmentService, EvaluationService evaluationService) {
        this.assignmentService = assignmentService;
        this.evaluationService = evaluationService;
    }

    @GetMapping("/assignments/mine")
    @PreAuthorize("hasRole('EVALUATOR')")
    public List<AssignmentView> myAssignments(Authentication auth) {
        return assignmentService.listMine(auth.getName());
    }

    @GetMapping("/assignments/{id}")
    @PreAuthorize("hasRole('EVALUATOR')")
    public AssignmentView myAssignment(@PathVariable String id, Authentication auth) {
        return assignmentService.getMine(id, auth.getName());
    }

    /** Submit score + remarks. Final: a second attempt returns 409. */
    @PostMapping("/evaluations")
    @PreAuthorize("hasRole('EVALUATOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public EvaluationView submit(@Valid @RequestBody CreateEvaluationRequest request, Authentication auth) {
        return evaluationService.create(request, auth.getName());
    }

    @GetMapping("/evaluations/mine")
    @PreAuthorize("hasRole('EVALUATOR')")
    public List<EvaluationView> myEvaluations(Authentication auth) {
        return evaluationService.listMine(auth.getName());
    }

    /** Admin: any evaluation. Evaluator: only their own. */
    @GetMapping("/evaluations/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','EVALUATOR')")
    public EvaluationView evaluation(@PathVariable String id, Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return evaluationService.get(id, auth.getName(), admin);
    }
}
