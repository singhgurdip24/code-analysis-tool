package com.example.codeanalysistool.dto;

import jakarta.validation.constraints.NotBlank;

public record RefactorRequest(
        @NotBlank String code,
        @NotBlank String language,
        String context
) {}
