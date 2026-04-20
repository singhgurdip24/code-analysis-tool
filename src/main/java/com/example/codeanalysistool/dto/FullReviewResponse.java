package com.example.codeanalysistool.dto;

import java.util.List;

public record FullReviewResponse(
        Analysis analysis,
        Refactor refactor,
        Tests tests,
        long totalMs
) {
    public record Analysis(
            String summary,
            List<AnalysisResponse.Issue> issues,
            List<AnalysisResponse.Suggestion> suggestions,
            String correctedCode
    ) {}

    public record Refactor(
            String refactoredCode,
            String explanation
    ) {}

    public record Tests(
            String testClassName,
            String testCode,
            List<String> edgeCases
    ) {}
}
