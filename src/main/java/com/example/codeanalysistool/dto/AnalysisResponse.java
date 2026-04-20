package com.example.codeanalysistool.dto;

import java.util.List;

// AnalysisResponse.java
public record AnalysisResponse(
        String summary,
        List<Issue> issues,
        List<Suggestion> suggestions,
        String correctedCode,
        long analysisMs
) {
    public record Issue(String severity, Integer line, String message) {}
    public record Suggestion(String title, String detail) {}
}
