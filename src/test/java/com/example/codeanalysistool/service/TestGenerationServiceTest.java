package com.example.codeanalysistool.service;

import com.example.codeanalysistool.component.ClaudeClient;
import com.example.codeanalysistool.dto.GenerateTestsRequest;
import com.example.codeanalysistool.dto.GenerateTestsResponse;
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
class TestGenerationServiceTest {

    @Mock ClaudeClient claudeClient;
    TestGenerationService service;

    @BeforeEach
    void setUp() {
        service = new TestGenerationService(claudeClient, new ObjectMapper());
    }

    private static final String VALID_JSON = """
            {
              "testClassName": "FooTest",
              "testCode": "@Test void test() {}",
              "edgeCases": ["null input", "empty string"]
            }
            """;

    @Test
    void generateTests_validJson_returnsResponse() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn(VALID_JSON);

        GenerateTestsResponse result = service.generateTests(
                new GenerateTestsRequest("code", "Foo", null));

        assertThat(result.testClassName()).isEqualTo("FooTest");
        assertThat(result.testCode()).isEqualTo("@Test void test() {}");
        assertThat(result.edgeCases()).containsExactly("null input", "empty string");
    }

    @Test
    void generateTests_withContext_succeeds() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn(VALID_JSON);

        GenerateTestsResponse result = service.generateTests(
                new GenerateTestsRequest("code", "Foo", "some context"));

        assertThat(result.testClassName()).isEqualTo("FooTest");
    }

    @Test
    void generateTests_jsonWrappedInFences_sanitizesAndParses() {
        when(claudeClient.complete(anyString(), anyInt()))
                .thenReturn("```json\n" + VALID_JSON.trim() + "\n```");

        GenerateTestsResponse result = service.generateTests(
                new GenerateTestsRequest("code", "Foo", null));

        assertThat(result.testClassName()).isEqualTo("FooTest");
    }

    @Test
    void generateTests_jsonWithTrailingFence_sanitizesAndParses() {
        when(claudeClient.complete(anyString(), anyInt()))
                .thenReturn(VALID_JSON.trim() + "\n```");

        GenerateTestsResponse result = service.generateTests(
                new GenerateTestsRequest("code", "Foo", null));

        assertThat(result.testClassName()).isEqualTo("FooTest");
    }

    @Test
    void generateTests_invalidJson_throwsInternalServerError() {
        when(claudeClient.complete(anyString(), anyInt())).thenReturn("not json at all");

        assertThatThrownBy(() -> service.generateTests(
                new GenerateTestsRequest("code", "Foo", null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    }
}
