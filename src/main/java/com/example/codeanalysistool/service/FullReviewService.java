package com.example.codeanalysistool.service;

import com.example.codeanalysistool.dto.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;

@Service
public class FullReviewService {

    private final CodeAnalysisService analysisService;
    private final RefactorService refactorService;
    private final TestGenerationService testGenerationService;
    private final Executor executor;

    public FullReviewService(
            CodeAnalysisService analysisService,
            RefactorService refactorService,
            TestGenerationService testGenerationService,
            @Qualifier("reviewExecutor") Executor executor) {
        this.analysisService = analysisService;
        this.refactorService = refactorService;
        this.testGenerationService = testGenerationService;
        this.executor = executor;
    }

    public FullReviewResponse fullReview(FullReviewRequest request) {
        long start = System.currentTimeMillis();

        AnalysisResponse analysis = analysisService.analyze(
                new AnalyzeRequest(request.code(), request.language(), request.context())
        );

        CompletableFuture<RefactorResponse> refactorFuture = CompletableFuture.supplyAsync(() ->
                refactorService.refactor(
                        new RefactorRequest(analysis.correctedCode(), request.language(), request.context())
                ), executor);

        CompletableFuture<GenerateTestsResponse> testsFuture = CompletableFuture.supplyAsync(() ->
                testGenerationService.generateTests(
                        new GenerateTestsRequest(analysis.correctedCode(), request.className(), request.context())
                ), executor);

        try {
            CompletableFuture.allOf(refactorFuture, testsFuture).join();

            RefactorResponse refactor = refactorFuture.get();
            GenerateTestsResponse tests = testsFuture.get();

            return new FullReviewResponse(
                    new FullReviewResponse.Analysis(
                            analysis.summary(),
                            analysis.issues(),
                            analysis.suggestions(),
                            analysis.correctedCode()
                    ),
                    new FullReviewResponse.Refactor(
                            refactor.refactoredCode(),
                            refactor.explanation()
                    ),
                    new FullReviewResponse.Tests(
                            tests.testClassName(),
                            tests.testCode(),
                            tests.edgeCases()
                    ),
                    System.currentTimeMillis() - start
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Full review interrupted", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Full review failed: " + e.getCause().getMessage(), e.getCause());
        }
    }
}
