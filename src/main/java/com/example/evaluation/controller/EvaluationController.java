package com.example.evaluation.controller;

import com.example.evaluation.dto.Dtos.*;
import com.example.evaluation.service.EvaluationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Note: there is deliberately NO endpoint that edits a submitted score.
 */
@RestController
@RequestMapping("/api")
public class EvaluationController {
    private final EvaluationService service;

    public EvaluationController(EvaluationService service) { this.service = service; }

    // ----- ADMIN -----
    @PostMapping("/evaluations")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public EvaluationView create(@Valid @RequestBody CreateEvaluationRequest r) { return service.create(r); }

    @GetMapping("/evaluations")
    @PreAuthorize("hasRole('ADMIN')")
    public List<EvaluationView> all() { return service.listAll(); }

    @GetMapping("/evaluators")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserView> evaluators() { return service.evaluators(); }

    @PutMapping("/evaluations/{id}/assignment")
    @PreAuthorize("hasRole('ADMIN')")
    public EvaluationView reassign(@PathVariable String id, @Valid @RequestBody ReassignRequest r) {
        return service.reassign(id, r.evaluatorId());
    }

    @DeleteMapping("/evaluations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.delete(id); }

    // ----- EVALUATOR -----
    @GetMapping("/evaluations/my")
    @PreAuthorize("hasRole('EVALUATOR')")
    public List<EvaluationView> mine(Authentication auth) { return service.listMine(auth.getName()); }

    @PostMapping("/evaluations/{id}/submit")
    @PreAuthorize("hasRole('EVALUATOR')")
    public EvaluationView submit(@PathVariable String id, @Valid @RequestBody SubmitRequest r, Authentication auth) {
        return service.submit(id, auth.getName(), r);
    }

    // ----- BOTH -----
    @GetMapping("/evaluations/{id}")
    public EvaluationView one(@PathVariable String id, Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return service.get(id, auth.getName(), admin);
    }
}
