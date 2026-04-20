package com.example.codeanalysistool.component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaudeClientTest {

    @Mock RestClient.Builder builder;
    @Mock RestClient restClient;
    @Mock(answer = Answers.RETURNS_SELF) RestClient.RequestBodyUriSpec requestBodyUriSpec;
    @Mock RestClient.ResponseSpec responseSpec;

    ClaudeClient claudeClient;

    @BeforeEach
    void setUp() {
        when(builder.baseUrl(anyString())).thenReturn(builder);
        when(builder.requestFactory(any())).thenReturn(builder);
        when(builder.build()).thenReturn(restClient);
        claudeClient = new ClaudeClient(builder, 5, 60);
        ReflectionTestUtils.setField(claudeClient, "apiKey", "test-api-key");
        ReflectionTestUtils.setField(claudeClient, "model", "claude-sonnet-4-6");
    }

    @SuppressWarnings("unchecked")
    private void stubChain(Map<?, ?> responseMap) {
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(Map.class)).thenReturn((Map) responseMap);
    }

    @Test
    void complete_endTurn_returnsText() {
        stubChain(Map.of(
                "stop_reason", "end_turn",
                "content", List.of(Map.of("text", "generated text"))
        ));

        String result = claudeClient.complete("my prompt", 1024);

        assertThat(result).isEqualTo("generated text");
    }

    @Test
    void complete_maxTokens_throwsUnprocessableEntity() {
        stubChain(Map.of(
                "stop_reason", "max_tokens",
                "content", List.of(Map.of("text", "partial..."))
        ));

        assertThatThrownBy(() -> claudeClient.complete("my prompt", 512))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(rse.getReason()).contains("max_tokens=512");
                });
    }
}
