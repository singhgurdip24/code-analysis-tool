package com.example.codeanalysistool.controller;

import com.example.codeanalysistool.dto.GenerateTestsRequest;
import com.example.codeanalysistool.dto.GenerateTestsResponse;
import com.example.codeanalysistool.service.TestGenerationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/generate-tests")
@Validated
public class GenerateTestsController {

    private final TestGenerationService testGenerationService;

    public GenerateTestsController(TestGenerationService testGenerationService) {
        this.testGenerationService = testGenerationService;
    }

    @PostMapping(consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<GenerateTestsResponse> generateTests(@Valid @RequestBody GenerateTestsRequest request) {
        return ResponseEntity.ok(testGenerationService.generateTests(request));
    }
}
