package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public abstract class AbstractClaudeService {

    protected final ClaudeClient claudeClient;
    protected final ObjectMapper objectMapper;

    protected AbstractClaudeService(ClaudeClient claudeClient, ObjectMapper objectMapper) {
        this.claudeClient = claudeClient;
        this.objectMapper = objectMapper;
    }

    protected JsonNode completeAndParse(String prompt, int maxTokens) {
        String rawJson = sanitizeJson(claudeClient.complete(prompt, maxTokens));
        try {
            return objectMapper.readTree(rawJson);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse Claude response", e);
        }
    }

    protected static String contextHint(String context) {
        return context != null ? "Additional context: " + context : "";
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
