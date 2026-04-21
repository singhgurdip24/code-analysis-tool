package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.config.PromptProperties;
import com.example.codeanalysistool.dto.RefactorRequest;
import com.example.codeanalysistool.dto.RefactorResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RefactorService extends AbstractClaudeService {

    private static final Logger log = LoggerFactory.getLogger(RefactorService.class);

    private final PromptProperties prompts;

    public RefactorService(ClaudeClient claudeClient, ObjectMapper objectMapper, PromptProperties prompts) {
        super(claudeClient, objectMapper);
        this.prompts = prompts;
    }

    public RefactorResponse refactor(RefactorRequest request) {
        long start = System.currentTimeMillis();
        log.info("Starting refactor: language={}", request.language());

        PromptProperties.PromptConfig config = prompts.refactor();
        JsonNode root = completeAndParse(
                config.template().formatted(request.language(), contextHint(request.context()), request.language(), request.code()),
                config.maxTokens()
        );
        log.debug("Refactor response received");

        RefactorResponse result = new RefactorResponse(
                root.path("refactoredCode").asText(),
                root.path("explanation").asText(),
                System.currentTimeMillis() - start
        );
        log.info("Refactor complete: language={}, durationMs={}", request.language(), result.refactorMs());
        return result;
    }
}
