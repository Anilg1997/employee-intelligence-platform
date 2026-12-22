
package com.employeeintelligence.api.controller;

import com.employeeintelligence.api.agent.EmployeeAiAgent;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class EmployeeAiAgentController {
    private static final int MAX_QUESTION_LENGTH = 2_000;

    private final EmployeeAiAgent employeeAiAgent;

    public EmployeeAiAgentController(EmployeeAiAgent employeeAiAgent) {
        this.employeeAiAgent = employeeAiAgent;
    }

    @PostMapping("/ask")
    @PreAuthorize("@securityMode.isDemoMode() or hasAnyAuthority('ROLE_SUPER_ADMIN', 'ROLE_HR_ADMIN', 'ROLE_HR_MANAGER', 'ROLE_HR_ANALYST')")
    public Map<String, String> ask(
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "The question field is required."
            );
        }
        if (question.length() > MAX_QUESTION_LENGTH) {
            throw new IllegalArgumentException("The question exceeds the maximum length.");
        }
        if (question.chars().anyMatch(character -> character < 32 && character != '\n' && character != '\r' && character != '\t')) {
            throw new IllegalArgumentException("The question contains invalid control characters.");
        }

        String answer = employeeAiAgent.ask(question);

        return Map.of(
                "question", question,
                "answer", answer
        );
    }
}
