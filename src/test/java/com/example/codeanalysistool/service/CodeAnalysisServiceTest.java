package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.dto.AnalysisResponse;
import com.example.codeanalysistool.dto.AnalyzeRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodeAnalysisServiceTest {

    @Mock ClaudeClient claudeClient;
    CodeAnalysisService service;

    @BeforeEach
    void setUp() {
        service = new CodeAnalysisService(claudeClient, new ObjectMapper());
    }

    private static final String VALID_JSON = """
            {
              "summary": "Good code",
              "issues": [{"severity": "LOW", "line": 1, "message": "minor issue"}],
              "suggestions": [{"title": "Use streams", "detail": "Replace loop with stream"}],
              "correctedCode": "public class Foo {}"
            }
            """;

    @Test
    void analyze_validJson_returnsResponse() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn(VALID_JSON);

        AnalysisResponse result = service.analyze(new AnalyzeRequest("code", "Java", null));

        assertThat(result.summary()).isEqualTo("Good code");
        assertThat(result.correctedCode()).isEqualTo("public class Foo {}");
        assertThat(result.issues()).hasSize(1);
        assertThat(result.issues().get(0).severity()).isEqualTo("LOW");
        assertThat(result.suggestions()).hasSize(1);
        assertThat(result.suggestions().get(0).title()).isEqualTo("Use streams");
    }

    @Test
    void analyze_withContext_includesContextAndSucceeds() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn(VALID_JSON);

        AnalysisResponse result = service.analyze(new AnalyzeRequest("code", "Java", "some context"));

        assertThat(result.summary()).isEqualTo("Good code");
    }

    @Test
    void analyze_jsonWithBackticks_stripsAndParses() {
        when(claudeClient.complete(anyString(), anyInt()))
                .thenReturn("```\n" + VALID_JSON.trim() + "\n```");

        AnalysisResponse result = service.analyze(new AnalyzeRequest("code", "Java", null));

        assertThat(result.summary()).isEqualTo("Good code");
    }

    @Test
    void analyze_jsonWithJsonPrefix_stripsAndParses() {
        when(claudeClient.complete(anyString(), anyInt()))
                .thenReturn("json\n" + VALID_JSON.trim());

        AnalysisResponse result = service.analyze(new AnalyzeRequest("code", "Java", null));

        assertThat(result.summary()).isEqualTo("Good code");
    }

    @Test
    void analyze_invalidJson_throwsInternalServerError() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn("not valid json {{{");

        assertThatThrownBy(() -> service.analyze(new AnalyzeRequest("code", "Java", null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    }
}
