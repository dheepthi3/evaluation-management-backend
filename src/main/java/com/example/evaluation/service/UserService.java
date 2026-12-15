package com.example.evaluation.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.evaluation.dto.Dtos.UserView;
import com.example.evaluation.model.User;
import com.example.evaluation.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public List<UserView> listEvaluators() {
        return users.findByRole(User.Role.EVALUATOR).stream()
                .sorted(Comparator.comparing(User::name, String.CASE_INSENSITIVE_ORDER))
                .map(u -> new UserView(u.id(), u.name(), u.email()))
                .toList();
    }
}
