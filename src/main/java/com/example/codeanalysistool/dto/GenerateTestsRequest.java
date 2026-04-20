package com.example.codeanalysistool.dto;

import jakarta.validation.constraints.NotBlank;

public record GenerateTestsRequest(
        @NotBlank String code,
        @NotBlank String className,
        String context
) {}
