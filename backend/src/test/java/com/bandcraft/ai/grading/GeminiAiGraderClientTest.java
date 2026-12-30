package com.bandcraft.ai.grading;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GeminiAiGraderClientTest {

    @Test
    @DisplayName("Extracts model output JSON and token usage from live /v1beta/interactions steps[] envelope")
    void shouldExtractInteractionsStepsResponseAndTokenUsage() {
        GeminiProperties props = new GeminiProperties();
        GeminiAiGraderClient client = new GeminiAiGraderClient(props, new ObjectMapper());

        String liveShape = """
                {
                  "id": "v1_sample_interaction",
                  "status": "completed",
                  "model": "gemini-helium",
                  "usage": {
                    "total_tokens": 342,
                    "total_input_tokens": 200,
                    "total_output_tokens": 18,
                    "total_thought_tokens": 124
                  },
                  "steps": [
                    {
                      "type": "thought",
                      "signature": "abc123"
                    },
                    {
                      "type": "model_output",
                      "content": [
                        {
                          "type": "text",
                          "text": "{\\"status\\":\\"ok\\"}"
                        }
                      ]
                    }
                  ]
                }
                """;

        AiGraderResult result = client.extractInteractionsResponse(liveShape, "gemini-4-helium", 7698);

        assertThat(result.rawJson()).isEqualTo("{\"status\":\"ok\"}");
        assertThat(result.modelName()).isEqualTo("gemini-helium");
        assertThat(result.promptTokens()).isEqualTo(200);
        assertThat(result.completionTokens()).isEqualTo(142); // 18 output + 124 thought tokens
        assertThat(result.latencyMs()).isEqualTo(7698);
    }
}
