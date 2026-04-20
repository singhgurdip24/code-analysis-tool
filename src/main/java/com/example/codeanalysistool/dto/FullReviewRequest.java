package com.example.codeanalysistool.dto;

import jakarta.validation.constraints.NotBlank;

public record FullReviewRequest(
        @NotBlank String code,
        @NotBlank String language,
        @NotBlank String className,
        String context
) {}
