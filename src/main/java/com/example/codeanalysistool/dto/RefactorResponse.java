package com.example.codeanalysistool.dto;

public record RefactorResponse(
        String refactoredCode,
        String explanation,
        long refactorMs
) {}
