package com.bandcraft.ai.grading;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.ai.gemini")
public class GeminiProperties {

    private String apiKey = "";
    private String baseUrl = "https://generativelanguage.googleapis.com";
    private String modelFree = "gemini-4-helium";
    private String modelPro = "gemini-4-helium";
    private List<String> fallbackModels = new ArrayList<>(List.of("gemini-4-hydrogen", "gemini-3.5-flash-lite"));
    private String thinkingLevel = "low";
    private int connectTimeoutMs = 10000;
    private int readTimeoutMs = 45000;
    private int maxRetries = 2;
    private long retryBackoffMs = 500;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl == null ? "https://generativelanguage.googleapis.com" : baseUrl.replaceAll("/+$", "");
    }

    public String getModelFree() {
        return modelFree;
    }

    public void setModelFree(String modelFree) {
        this.modelFree = (modelFree == null || modelFree.isBlank()) ? "gemini-4-helium" : modelFree.trim();
    }

    public String getModelPro() {
        return modelPro;
    }

    public void setModelPro(String modelPro) {
        this.modelPro = (modelPro == null || modelPro.isBlank()) ? this.modelFree : modelPro.trim();
    }

    public List<String> getFallbackModels() {
        return fallbackModels;
    }

    public void setFallbackModels(List<String> fallbackModels) {
        if (fallbackModels == null) {
            this.fallbackModels = new ArrayList<>();
            return;
        }
        this.fallbackModels = fallbackModels.stream()
                .filter(m -> m != null && !m.isBlank())
                .map(String::trim)
                .toList();
    }

    public String getThinkingLevel() {
        return thinkingLevel;
    }

    public void setThinkingLevel(String thinkingLevel) {
        this.thinkingLevel = thinkingLevel == null ? "" : thinkingLevel.trim();
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = Math.max(0, maxRetries);
    }

    public long getRetryBackoffMs() {
        return retryBackoffMs;
    }

    public void setRetryBackoffMs(long retryBackoffMs) {
        this.retryBackoffMs = Math.max(0, retryBackoffMs);
    }
}
