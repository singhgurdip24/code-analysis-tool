package com.example.codeanalysistool.exception;

import com.example.codeanalysistool.service.CodeAnalysisService;
import com.example.codeanalysistool.controller.AnalyzeController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.CompletionException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalyzeController.class)
class GlobalExceptionHandlerTest {

    @Autowired MockMvc mockMvc;
    @MockBean CodeAnalysisService analysisService;

    private static final String VALID_BODY = """
            {"code": "class Foo {}", "language": "Java"}
            """;

    @Test
    void validationError_returns400WithErrorResponse() throws Exception {
        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"language": "Java"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void responseStatusException_returnsCorrectStatus() throws Exception {
        when(analysisService.analyze(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Token limit exceeded"));

        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("API_ERROR"))
                .andExpect(jsonPath("$.message").value("Token limit exceeded"));
    }

    @Test
    void completionException_wrappingResponseStatusException_returnsCorrectStatus() throws Exception {
        ResponseStatusException cause = new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Truncated");
        when(analysisService.analyze(any())).thenThrow(new CompletionException(cause));

        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("API_ERROR"));
    }

    @Test
    void completionException_wrappingRuntimeException_returns500() throws Exception {
        when(analysisService.analyze(any()))
                .thenThrow(new CompletionException(new RuntimeException("task failed")));

        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("PROCESSING_ERROR"))
                .andExpect(jsonPath("$.message").value("task failed"));
    }

    @Test
    void unhandledException_returns500WithInternalError() throws Exception {
        when(analysisService.analyze(any())).thenThrow(new RuntimeException("unexpected"));

        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
