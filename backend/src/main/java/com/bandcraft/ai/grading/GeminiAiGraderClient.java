package com.bandcraft.ai.grading;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Production HTTP client calling Google Gemini's Interactions API (/v1beta/interactions)
 * with x-goog-api-key header authentication, structured JSON schema enforcement,
 * 10s connect / 45s read timeouts, and token/latency telemetry extraction.
 */
@Component
public class GeminiAiGraderClient implements AiGraderClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiGraderClient.class);
    private static final String INTERACTIONS_PATH = "/v1beta/interactions";

    private final GeminiProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public GeminiAiGraderClient(GeminiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;

        HttpClient jdkHttpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(jdkHttpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(properties.getReadTimeoutMs()));

        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public AiGraderResult grade(AiGraderRequest request) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank() || apiKey.startsWith("replace_")) {
            throw new AiProviderUnavailableException(
                    "AI grading API key is not configured on the server.",
                    false
            );
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.modelName());
        body.put("system_instruction", request.systemInstruction());
        body.put("input", request.userInput());
        if (request.responseSchema() != null && !request.responseSchema().isEmpty()) {
            body.put("response_mime_type", "application/json");
            body.put("response_format", request.responseSchema());
        }
        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", 0.2);
        if (properties.getThinkingLevel() != null && !properties.getThinkingLevel().isBlank()) {
            generationConfig.put("thinking_level", properties.getThinkingLevel());
        }
        body.put("generation_config", generationConfig);

        long startNanos = System.nanoTime();
        try {
            String responseBody = restClient.post()
                    .uri(INTERACTIONS_PATH)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            int latencyMs = (int) Math.min(Integer.MAX_VALUE, (System.nanoTime() - startNanos) / 1_000_000L);
            AiGraderResult result = extractInteractionsResponse(responseBody, request.modelName(), latencyMs);

            log.info(
                    "Gemini grading succeeded: model={}, examSystem={}, promptTokens={}, completionTokens={}, latencyMs={}",
                    result.modelName(),
                    request.examSystem(),
                    result.promptTokens(),
                    result.completionTokens(),
                    result.latencyMs()
            );
            return result;
        } catch (RestClientResponseException ex) {
            int statusCode = ex.getStatusCode().value();
            int latencyMs = (int) Math.min(Integer.MAX_VALUE, (System.nanoTime() - startNanos) / 1_000_000L);
            boolean retryable = statusCode == 429 || statusCode >= 500;
            log.warn(
                    "Gemini API HTTP error: status={}, model={}, retryable={}, latencyMs={}",
                    statusCode,
                    request.modelName(),
                    retryable,
                    latencyMs
            );
            throw new AiProviderUnavailableException(
                    "Gemini API returned HTTP " + statusCode + ".",
                    ex,
                    retryable
            );
        } catch (ResourceAccessException ex) {
            int latencyMs = (int) Math.min(Integer.MAX_VALUE, (System.nanoTime() - startNanos) / 1_000_000L);
            log.warn(
                    "Gemini API network/timeout error: model={}, latencyMs={}, cause={}",
                    request.modelName(),
                    latencyMs,
                    ex.getMessage()
            );
            throw new AiProviderUnavailableException("Gemini API request timed out or lost connection.", ex, true);
        }
    }

    /**
     * Parses Gemini Interactions API (/v1beta/interactions) response JSON, extracting the model's
     * text payload and input/output token counts cleanly. Supports steps[], outputs[], and candidates[] shapes.
     */
    AiGraderResult extractInteractionsResponse(String responseBody, String requestedModel, int latencyMs) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new AiProviderUnavailableException("Gemini returned an empty HTTP body.", true);
        }

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            String text = extractTextPayload(root);
            if (text == null || text.isBlank()) {
                throw new AiProviderUnavailableException("Gemini response contained no model output text.", true);
            }

            String resolvedModel = root.hasNonNull("model") && !root.get("model").asText().isBlank()
                    ? root.get("model").asText()
                    : requestedModel;

            int promptTokens = 0;
            int completionTokens = 0;

            JsonNode usage = root.get("usage");
            if (usage != null && usage.isObject()) {
                promptTokens = usage.path("total_input_tokens").asInt(0);
                int outputTokens = usage.path("total_output_tokens").asInt(0);
                int thoughtTokens = usage.path("total_thought_tokens").asInt(0);
                completionTokens = outputTokens + thoughtTokens;
            } else if (root.has("usageMetadata")) {
                JsonNode meta = root.get("usageMetadata");
                promptTokens = meta.path("promptTokenCount").asInt(0);
                int candTokens = meta.path("candidatesTokenCount").asInt(0);
                int thoughts = meta.path("thoughtsTokenCount").asInt(0);
                completionTokens = candTokens + thoughts;
            }

            return new AiGraderResult(text, resolvedModel, promptTokens, completionTokens, latencyMs);
        } catch (AiProviderUnavailableException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiProviderUnavailableException("Failed to read Gemini response envelope.", ex, true);
        }
    }

    private String extractTextPayload(JsonNode root) {
        // Shape 1 (verified live on /v1beta/interactions): steps[].type == "model_output" -> content[].text
        JsonNode steps = root.get("steps");
        if (steps != null && steps.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode step : steps) {
                if ("model_output".equals(step.path("type").asText())) {
                    JsonNode content = step.get("content");
                    if (content != null && content.isArray()) {
                        for (JsonNode part : content) {
                            if ("text".equals(part.path("type").asText()) && part.hasNonNull("text")) {
                                sb.append(part.get("text").asText());
                            }
                        }
                    }
                }
            }
            if (!sb.isEmpty()) {
                return sb.toString();
            }
        }

        // Shape 2 (/v1beta/interactions outputs[] variant)
        JsonNode outputs = root.get("outputs");
        if (outputs != null && outputs.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode output : outputs) {
                if (output.hasNonNull("text")) {
                    sb.append(output.get("text").asText());
                } else if (output.has("content") && output.get("content").isArray()) {
                    for (JsonNode part : output.get("content")) {
                        if (part.hasNonNull("text")) {
                            sb.append(part.get("text").asText());
                        }
                    }
                }
            }
            if (!sb.isEmpty()) {
                return sb.toString();
            }
        }

        // Shape 3 (standard :generateContent candidates[] fallback)
        JsonNode candidates = root.get("candidates");
        if (candidates != null && candidates.isArray() && !candidates.isEmpty()) {
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (parts.isArray()) {
                StringBuilder sb = new StringBuilder();
                for (JsonNode part : parts) {
                    if (part.hasNonNull("text") && !part.path("thought").asBoolean(false)) {
                        sb.append(part.get("text").asText());
                    }
                }
                if (!sb.isEmpty()) {
                    return sb.toString();
                }
            }
        }

        return null;
    }
}
