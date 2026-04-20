package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.dto.AnalysisResponse;
import com.example.codeanalysistool.dto.AnalyzeRequest;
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
public class CodeAnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(CodeAnalysisService.class);

    private final ClaudeClient claudeClient;
    private final ObjectMapper objectMapper;

    public CodeAnalysisService(ClaudeClient claudeClient, ObjectMapper objectMapper) {
        this.claudeClient = claudeClient;
        this.objectMapper = objectMapper;
    }

    public AnalysisResponse analyze(AnalyzeRequest request) {
        long start = System.currentTimeMillis();

        logger.info("Starting code analysis: language={}", request.language());
        String prompt = buildPrompt(request);
        String rawJson = claudeClient.complete(prompt, 2048);
        logger.debug("Raw response received: chars={}", rawJson.length());
        rawJson = rawJson.replaceAll("```", "").trim();
        if (rawJson.startsWith("json")) {
            rawJson = rawJson.substring(4).trim();
        }
        try {
            JsonNode root = objectMapper.readTree(rawJson);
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
        } catch (JsonProcessingException e) {
            logger.error("Failed to parse analysis response: chars={}", rawJson.length(), e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to parse analysis result", e);
        }
    }

    private String buildPrompt(AnalyzeRequest req) {
        return """
        You are a senior %s code reviewer. Analyze the code below.

        Rules:
        - Respond with ONLY raw JSON. No markdown, no ```json, no ``` fences, no explanation.
        - Your entire response must start with { and end with }
        - In correctedCode, fix ALL issues.
        - correctedCode must be the full corrected source, not a diff or snippet.
        - Do not add comments like "// fixed" inside correctedCode unless they aid understanding.

        JSON schema:
        {
          "summary": "<2–3 sentence overview>",
          "issues": [
            { "severity": "HIGH|MEDIUM|LOW", "line": <int or null>, "message": "<description>" }
          ],
          "suggestions": [
            { "title": "<short label>", "detail": "<actionable advice>" }
          ],
          "correctedCode": "<full corrected source code as a single escaped string>"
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
}
