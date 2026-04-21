package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.config.PromptProperties;
import com.example.codeanalysistool.dto.AnalysisResponse;
import com.example.codeanalysistool.dto.AnalyzeRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CodeAnalysisService extends AbstractClaudeService {

    private static final Logger logger = LoggerFactory.getLogger(CodeAnalysisService.class);

    private final PromptProperties prompts;

    public CodeAnalysisService(ClaudeClient claudeClient, ObjectMapper objectMapper, PromptProperties prompts) {
        super(claudeClient, objectMapper);
        this.prompts = prompts;
    }

    public AnalysisResponse analyze(AnalyzeRequest request) {
        long start = System.currentTimeMillis();
        logger.info("Starting code analysis: language={}", request.language());

        PromptProperties.PromptConfig config = prompts.analyze();
        JsonNode root = completeAndParse(
                config.template().formatted(request.language(), contextHint(request.context()), request.language(), request.code()),
                config.maxTokens()
        );
        logger.debug("Raw response received");

        AnalysisResponse result = new AnalysisResponse(
                root.path("summary").asText(),
                objectMapper.convertValue(root.path("issues"),
                        new TypeReference<List<AnalysisResponse.Issue>>() {}),
                objectMapper.convertValue(root.path("suggestions"),
                        new TypeReference<List<AnalysisResponse.Suggestion>>() {}),
                root.path("correctedCode").asText(),
                System.currentTimeMillis() - start
        );
        logger.info("Code analysis complete: language={}, issues={}, durationMs={}",
                request.language(), result.issues().size(), result.analysisMs());
        return result;
    }
}
