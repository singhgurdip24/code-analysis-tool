package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.dto.RefactorRequest;
import com.example.codeanalysistool.dto.RefactorResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RefactorService {

    private final ClaudeClient claudeClient;
    private final ObjectMapper objectMapper;

    public RefactorService(ClaudeClient claudeClient, ObjectMapper objectMapper) {
        this.claudeClient = claudeClient;
        this.objectMapper = objectMapper;
    }

    public RefactorResponse refactor(RefactorRequest request) {
        long start = System.currentTimeMillis();

        String rawJson = sanitizeJson(claudeClient.complete(buildPrompt(request), 2048));

        try {
            JsonNode root = objectMapper.readTree(rawJson);
            return new RefactorResponse(
                    root.path("refactoredCode").asText(),
                    root.path("explanation").asText(),
                    System.currentTimeMillis() - start
            );
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse refactor result", e);
        }
    }

    private String buildPrompt(RefactorRequest req) {
        return """
            You are a senior %s engineer. Refactor the code below for improved readability, \
            maintainability, and performance without changing its external behaviour.

            Rules:
            - Respond with ONLY raw JSON. No markdown, no ```json, no ``` fences, no explanation.
            - Your entire response must start with { and end with }
            - refactoredCode must be the full refactored source including all import statements.
            - explanation must be a clear, human-readable summary of every change made and why.

            JSON schema:
            {
              "refactoredCode": "<full refactored source as escaped string>",
              "explanation": "<detailed explanation of all changes made>"
            }

            %s

```%s
            %s
```
            """.formatted(
                req.language(),
                req.context() != null ? "Additional context: " + req.context() : "",
                req.language(),
                req.code()
        );
    }

    private String sanitizeJson(String raw) {
        String cleaned = raw.strip();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("```json", "").replaceFirst("```", "").strip();
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.lastIndexOf("```")).strip();
        }
        return cleaned;
    }
}
