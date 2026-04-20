package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.dto.GenerateTestsRequest;
import com.example.codeanalysistool.dto.GenerateTestsResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TestGenerationService {

    private static final Logger log = LoggerFactory.getLogger(TestGenerationService.class);

    private final ClaudeClient claudeClient;
    private final ObjectMapper objectMapper;

    public TestGenerationService(ClaudeClient claudeClient, ObjectMapper objectMapper) {
        this.claudeClient = claudeClient;
        this.objectMapper = objectMapper;
    }

    public GenerateTestsResponse generateTests(GenerateTestsRequest request) {
        long start = System.currentTimeMillis();
        log.info("Starting test generation: className={}", request.className());

        String rawJson = sanitizeJson(claudeClient.complete(buildPrompt(request), 4096));
        log.debug("Test generation response received: chars={}", rawJson.length());

        try {
            JsonNode root = objectMapper.readTree(rawJson);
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
        } catch (JsonProcessingException e) {
            log.error("Failed to parse test generation response: chars={}", rawJson.length(), e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse test generation result", e);
        }
    }

    private String buildPrompt(GenerateTestsRequest req) {
        return """
            You are a senior Java test engineer. Generate comprehensive JUnit 5 tests for the class below.

            Rules:
            - Respond with ONLY raw JSON. No markdown, no ```json, no ``` fences, no explanation.
            - Your entire response must start with { and end with }
            - testCode must be a complete, compilable JUnit 5 test class.
            - testCode must include ALL necessary import statements at the top:
                * org.junit.jupiter.api.Test
                * org.junit.jupiter.api.Assertions.*
                * org.junit.jupiter.api.BeforeEach (if setup is needed)
                * org.mockito.* imports if mocking is needed
                * Any other imports required for the tested class
            - Use @ExtendWith(MockitoExtension.class) if mocking dependencies.
            - Cover happy path, edge cases, and expected exceptions using assertThrows.
            - Each test method must have a descriptive name in the format: methodName_scenario_expectedResult.
            - edgeCases must list edge cases as plain English strings (not code).
            - className to test is: %s

            JSON schema:
            {
              "testClassName": "%sTest",
              "testCode": "<full JUnit 5 test class source as escaped string>",
              "edgeCases": ["<edge case description>", "..."]
            }

            %s

```java
            %s
```
            """.formatted(
                req.className(),
                req.className(),
                req.context() != null ? "Additional context: " + req.context() : "",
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
