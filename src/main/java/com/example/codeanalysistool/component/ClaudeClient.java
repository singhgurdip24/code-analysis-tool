package com.example.codeanalysistool.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class ClaudeClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudeClient.class);

    private final RestClient restClient;

    @Value("${anthropic.api-key}")
    private String apiKey;

    @Value("${claude.model:claude-sonnet-4-6}")
    private String model;

    public ClaudeClient(
            RestClient.Builder builder,
            @Value("${claude.connect-timeout-seconds:5}") int connectTimeoutSeconds,
            @Value("${claude.read-timeout-seconds:120}") int readTimeoutSeconds
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(connectTimeoutSeconds).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(readTimeoutSeconds).toMillis());
        this.restClient = builder
                .baseUrl("https://api.anthropic.com")
                .requestFactory(factory)
                .build();
    }

    public String complete(String prompt, int maxTokens) {
        log.debug("Calling Claude API: model={}, maxTokens={}, promptChars={}", model, maxTokens, prompt.length());
        long start = System.currentTimeMillis();

        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        Map<?, ?> response = restClient.post()
                .uri("/v1/messages")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        String stopReason = (String) response.get("stop_reason");
        log.debug("Claude responded in {}ms: stopReason={}", System.currentTimeMillis() - start, stopReason);

        if ("max_tokens".equals(stopReason)) {
            log.warn("Claude response truncated: model={}, maxTokens={}, promptChars={}", model, maxTokens, prompt.length());
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Claude response was truncated (max_tokens=" + maxTokens + " reached). Increase the token limit for this call.");
        }

        List<?> content = (List<?>) response.get("content");
        Map<?, ?> firstBlock = (Map<?, ?>) content.get(0);
        String text = (String) firstBlock.get("text");
        log.debug("Claude response received: responseChars={}", text.length());
        return text;
    }
}
