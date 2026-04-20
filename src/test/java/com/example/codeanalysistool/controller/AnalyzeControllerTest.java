package com.example.codeanalysistool.controller;

import com.example.codeanalysistool.dto.AnalysisResponse;
import com.example.codeanalysistool.service.CodeAnalysisService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

@WebMvcTest(AnalyzeController.class)
class AnalyzeControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean CodeAnalysisService analysisService;

    @Test
    void analyze_validRequest_returns200WithResponse() throws Exception {
        AnalysisResponse response = new AnalysisResponse(
                "Looks fine", List.of(), List.of(), "class Foo {}", 100L);
        when(analysisService.analyze(any())).thenReturn(response);

        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "language": "Java"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Looks fine"))
                .andExpect(jsonPath("$.correctedCode").value("class Foo {}"));
    }

    @Test
    void analyze_withOptionalContext_returns200() throws Exception {
        AnalysisResponse response = new AnalysisResponse(
                "summary", List.of(), List.of(), "code", 50L);
        when(analysisService.analyze(any())).thenReturn(response);

        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "language": "Java", "context": "Spring Boot app"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("summary"));
    }

    @Test
    void analyze_missingCode_returns400WithFieldError() throws Exception {
        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"language": "Java"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void analyze_missingLanguage_returns400WithFieldError() throws Exception {
        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.language").exists());
    }

    @Test
    void analyze_blankCode_returns400WithFieldError() throws Exception {
        mockMvc.perform(post("/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "   ", "language": "Java"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }
}
