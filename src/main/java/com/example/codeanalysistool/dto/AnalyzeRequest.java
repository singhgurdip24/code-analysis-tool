package com.example.codeanalysistool.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

// AnalyzeRequest.java
public record AnalyzeRequest(
        @NotBlank String code,
        @NotBlank String language,
        String context          // optional extra hint
) {}

