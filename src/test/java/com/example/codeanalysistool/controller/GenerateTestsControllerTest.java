package com.example.codeanalysistool.controller;

import com.example.codeanalysistool.dto.GenerateTestsResponse;
import com.example.codeanalysistool.service.TestGenerationService;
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

@WebMvcTest(GenerateTestsController.class)
class GenerateTestsControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean TestGenerationService testGenerationService;

    @Test
    void generateTests_validRequest_returns200WithResponse() throws Exception {
        GenerateTestsResponse response = new GenerateTestsResponse(
                "FooTest", "@Test void test() {}", List.of("null input", "empty list"), 150L);
        when(testGenerationService.generateTests(any())).thenReturn(response);

        mockMvc.perform(post("/generate-tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "className": "Foo"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testClassName").value("FooTest"))
                .andExpect(jsonPath("$.testCode").value("@Test void test() {}"))
                .andExpect(jsonPath("$.edgeCases[0]").value("null input"))
                .andExpect(jsonPath("$.generationMs").value(150));
    }

    @Test
    void generateTests_withOptionalContext_returns200() throws Exception {
        GenerateTestsResponse response = new GenerateTestsResponse(
                "FooTest", "test", List.of(), 100L);
        when(testGenerationService.generateTests(any())).thenReturn(response);

        mockMvc.perform(post("/generate-tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "className": "Foo", "context": "Spring service"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void generateTests_missingCode_returns400() throws Exception {
        mockMvc.perform(post("/generate-tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"className": "Foo"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void generateTests_missingClassName_returns400() throws Exception {
        mockMvc.perform(post("/generate-tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.className").exists());
    }

    @Test
    void generateTests_blankClassName_returns400() throws Exception {
        mockMvc.perform(post("/generate-tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "class Foo {}", "className": "  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.className").exists());
    }
}
