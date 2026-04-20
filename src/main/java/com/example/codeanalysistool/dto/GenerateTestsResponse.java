package com.example.codeanalysistool.dto;

import java.util.List;

public record GenerateTestsResponse(
        String testClassName,
        String testCode,
        List<String> edgeCases,
        long generationMs
) {}
