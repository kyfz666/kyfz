package com.example.aiproject.model;

import java.time.Duration;

public record ModelConfig(String baseUrl, String modelName, String apiKeyEnv,
                          Duration timeout, int maxRetries) {

    public ModelConfig(String baseUrl, String modelName, String apiKeyEnv) {
        this(baseUrl, modelName, apiKeyEnv, Duration.ofSeconds(60), 2);
    }

    public ModelConfig {
        if (baseUrl == null || baseUrl.isBlank() || modelName == null || modelName.isBlank()
                || apiKeyEnv == null || apiKeyEnv.isBlank() || timeout == null || timeout.isZero()
                || timeout.isNegative() || maxRetries < 0) {
            throw new IllegalArgumentException("模型配置无效");
        }
    }
}
