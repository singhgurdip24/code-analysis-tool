package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.dto.RefactorRequest;
import com.example.codeanalysistool.dto.RefactorResponse;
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
class RefactorServiceTest {

    @Mock ClaudeClient claudeClient;
    RefactorService service;

    @BeforeEach
    void setUp() {
        service = new RefactorService(claudeClient, new ObjectMapper());
    }

    private static final String VALID_JSON =
            """
            {"refactoredCode": "public class Bar {}", "explanation": "Renamed for clarity"}
            """;

    @Test
    void refactor_validJson_returnsResponse() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn(VALID_JSON);

        RefactorResponse result = service.refactor(new RefactorRequest("code", "Java", null));

        assertThat(result.refactoredCode()).isEqualTo("public class Bar {}");
        assertThat(result.explanation()).isEqualTo("Renamed for clarity");
    }

    @Test
    void refactor_withContext_succeeds() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn(VALID_JSON);

        RefactorResponse result = service.refactor(new RefactorRequest("code", "Java", "context hint"));

        assertThat(result.refactoredCode()).isEqualTo("public class Bar {}");
    }

    @Test
    void refactor_jsonWrappedInFences_sanitizesAndParses() {
        when(claudeClient.complete(anyString(), anyInt()))
                .thenReturn("```json\n" + VALID_JSON.trim() + "\n```");

        RefactorResponse result = service.refactor(new RefactorRequest("code", "Java", null));

        assertThat(result.refactoredCode()).isEqualTo("public class Bar {}");
    }

    @Test
    void refactor_jsonWithTrailingFence_sanitizesAndParses() {
        when(claudeClient.complete(anyString(), anyInt()))
                .thenReturn(VALID_JSON.trim() + "\n```");

        RefactorResponse result = service.refactor(new RefactorRequest("code", "Java", null));

        assertThat(result.refactoredCode()).isEqualTo("public class Bar {}");
    }

    @Test
    void refactor_invalidJson_throwsInternalServerError() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn("{invalid}");

        assertThatThrownBy(() -> service.refactor(new RefactorRequest("code", "Java", null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    }
}
