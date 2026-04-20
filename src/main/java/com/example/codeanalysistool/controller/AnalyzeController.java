package com.example.codeanalysistool.controller;

import com.example.codeanalysistool.dto.AnalysisResponse;
import com.example.codeanalysistool.dto.AnalyzeRequest;
import com.example.codeanalysistool.service.CodeAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/analyze")
@Validated
public class AnalyzeController {

    private final CodeAnalysisService analysisService;

    public AnalyzeController(CodeAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping(consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<AnalysisResponse> analyze(@Valid @RequestBody AnalyzeRequest request) {
        return ResponseEntity.ok(analysisService.analyze(request));
    }
}
