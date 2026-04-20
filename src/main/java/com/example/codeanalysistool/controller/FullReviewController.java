package com.example.codeanalysistool.controller;

import com.example.codeanalysistool.dto.FullReviewRequest;
import com.example.codeanalysistool.dto.FullReviewResponse;
import com.example.codeanalysistool.service.FullReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping("/full-review")
@Validated
public class FullReviewController {

    private final FullReviewService fullReviewService;

    public FullReviewController(FullReviewService fullReviewService) {
        this.fullReviewService = fullReviewService;
    }

    @PostMapping(consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<FullReviewResponse> fullReview(@Valid @RequestBody FullReviewRequest request) {
        return ResponseEntity.ok(fullReviewService.fullReview(request));
    }
}
