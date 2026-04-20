package com.example.codeanalysistool.service;

import com.example.codeanalysistool.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FullReviewServiceTest {

    @Mock CodeAnalysisService analysisService;
    @Mock RefactorService refactorService;
    @Mock TestGenerationService testGenerationService;
    FullReviewService service;

    @BeforeEach
    void setUp() {
        service = new FullReviewService(analysisService, refactorService, testGenerationService, Runnable::run);
    }

    private static final FullReviewRequest REQUEST =
            new FullReviewRequest("class Foo {}", "Java", "Foo", null);

    private static final AnalysisResponse ANALYSIS = new AnalysisResponse(
            "All good", List.of(), List.of(), "class Foo { /* fixed */ }", 10L);
    private static final RefactorResponse REFACTOR =
            new RefactorResponse("class Foo { /* refactored */ }", "Cleaned up", 20L);
    private static final GenerateTestsResponse TESTS =
            new GenerateTestsResponse("FooTest", "@Test void test() {}", List.of("null input"), 30L);

    @Test
    void fullReview_success_returnsCompleteResponse() {
        when(analysisService.analyze(any())).thenReturn(ANALYSIS);
        when(refactorService.refactor(any())).thenReturn(REFACTOR);
        when(testGenerationService.generateTests(any())).thenReturn(TESTS);

        FullReviewResponse result = service.fullReview(REQUEST);

        assertThat(result.analysis().summary()).isEqualTo("All good");
        assertThat(result.analysis().correctedCode()).isEqualTo("class Foo { /* fixed */ }");
        assertThat(result.refactor().refactoredCode()).isEqualTo("class Foo { /* refactored */ }");
        assertThat(result.refactor().explanation()).isEqualTo("Cleaned up");
        assertThat(result.tests().testClassName()).isEqualTo("FooTest");
        assertThat(result.tests().testCode()).isEqualTo("@Test void test() {}");
        assertThat(result.tests().edgeCases()).containsExactly("null input");
        assertThat(result.totalMs()).isGreaterThanOrEqualTo(0L);
    }

    @Test
    void fullReview_withContext_propagatesContextToAllServices() {
        FullReviewRequest requestWithContext =
                new FullReviewRequest("class Foo {}", "Java", "Foo", "extra context");
        when(analysisService.analyze(any())).thenReturn(ANALYSIS);
        when(refactorService.refactor(any())).thenReturn(REFACTOR);
        when(testGenerationService.generateTests(any())).thenReturn(TESTS);

        FullReviewResponse result = service.fullReview(requestWithContext);

        assertThat(result.analysis().summary()).isEqualTo("All good");
    }

    @Test
    void fullReview_analysisFails_throwsRuntimeException() {
        when(analysisService.analyze(any())).thenThrow(new RuntimeException("analysis failed"));

        assertThatThrownBy(() -> service.fullReview(REQUEST))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("analysis failed");
    }

    @Test
    void fullReview_refactorFails_throwsCompletionException() {
        when(analysisService.analyze(any())).thenReturn(ANALYSIS);
        when(refactorService.refactor(any())).thenThrow(new RuntimeException("refactor failed"));
        when(testGenerationService.generateTests(any())).thenReturn(TESTS);

        assertThatThrownBy(() -> service.fullReview(REQUEST))
                .isInstanceOf(CompletionException.class)
                .hasMessageContaining("refactor failed");
    }

    @Test
    void fullReview_testGenerationFails_throwsCompletionException() {
        when(analysisService.analyze(any())).thenReturn(ANALYSIS);
        when(refactorService.refactor(any())).thenReturn(REFACTOR);
        when(testGenerationService.generateTests(any())).thenThrow(new RuntimeException("tests failed"));

        assertThatThrownBy(() -> service.fullReview(REQUEST))
                .isInstanceOf(CompletionException.class)
                .hasMessageContaining("tests failed");
    }
}
