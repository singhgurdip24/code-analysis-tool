package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.config.PromptProperties;
import com.example.codeanalysistool.dto.GenerateTestsRequest;
import com.example.codeanalysistool.dto.GenerateTestsResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TestGenerationService extends AbstractClaudeService {

    private static final Logger log = LoggerFactory.getLogger(TestGenerationService.class);

    private final PromptProperties prompts;

    public TestGenerationService(ClaudeClient claudeClient, ObjectMapper objectMapper, PromptProperties prompts) {
        super(claudeClient, objectMapper);
        this.prompts = prompts;
    }

    public GenerateTestsResponse generateTests(GenerateTestsRequest request) {
        long start = System.currentTimeMillis();
        log.info("Starting test generation: className={}", request.className());

        PromptProperties.PromptConfig config = prompts.testGeneration();
        JsonNode root = completeAndParse(
                config.template().formatted(request.className(), request.className(), contextHint(request.context()), request.code()),
                config.maxTokens()
        );
        log.debug("Test generation response received");

        GenerateTestsResponse result = new GenerateTestsResponse(
                root.path("testClassName").asText(),
                root.path("testCode").asText(),
                objectMapper.convertValue(root.path("edgeCases"),
                        new TypeReference<List<String>>() {}),
                System.currentTimeMillis() - start
        );
        log.info("Test generation complete: className={}, edgeCases={}, durationMs={}",
                request.className(), result.edgeCases().size(), result.generationMs());
        return result;
    }
}
