package com.example.codeanalysistool.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("claude.prompts")
public record PromptProperties(
        PromptConfig analyze,
        PromptConfig refactor,
        PromptConfig testGeneration
) {
    public record PromptConfig(String template, int maxTokens) {}
}
