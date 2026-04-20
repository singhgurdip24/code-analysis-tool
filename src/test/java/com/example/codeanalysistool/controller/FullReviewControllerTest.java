package com.example.codeanalysistool.controller;

import com.example.codeanalysistool.dto.FullReviewResponse;
import com.example.codeanalysistool.service.FullReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FullReviewController.class)
class FullReviewControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean FullReviewService fullReviewService;

    private static final FullReviewResponse RESPONSE = new FullReviewResponse(
            new FullReviewResponse.Analysis("summary", List.of(), List.of(), "class Foo {}"),
            new FullReviewResponse.Refactor("class Foo { /* refactored */ }", "Cleaned up"),
            new FullReviewResponse.Tests("FooTest", "@Test void test() {}", List.of("null input")),
            500L
    );

    @Test
    void fullReview_validRequest_returns200WithResponse() throws Exception {
        when(fullReviewService.fullReview(any())).thenReturn(RESPONSE);

        mockMvc.perform(post("/full-review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "language": "Java", "className": "Foo"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysis.summary").value("summary"))
                .andExpect(jsonPath("$.refactor.refactoredCode").value("class Foo { /* refactored */ }"))
                .andExpect(jsonPath("$.tests.testClassName").value("FooTest"))
                .andExpect(jsonPath("$.totalMs").value(500));
    }

    @Test
    void fullReview_withOptionalContext_returns200() throws Exception {
        when(fullReviewService.fullReview(any())).thenReturn(RESPONSE);

        mockMvc.perform(post("/full-review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "language": "Java", "className": "Foo", "context": "hint"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void fullReview_missingCode_returns400() throws Exception {
        mockMvc.perform(post("/full-review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"language": "Java", "className": "Foo"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void fullReview_missingLanguage_returns400() throws Exception {
        mockMvc.perform(post("/full-review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "className": "Foo"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.language").exists());
    }

    @Test
    void fullReview_missingClassName_returns400() throws Exception {
        mockMvc.perform(post("/full-review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "language": "Java"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.className").exists());
    }
}
