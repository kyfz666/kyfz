package com.example.aiproject.model;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "model")
public record ModelProperties(String baseUrl, String modelName, String apiKeyEnv,
                              Duration timeout, int maxRetries) {

    public ModelConfig toModelConfig() {
        return new ModelConfig(baseUrl, modelName, apiKeyEnv, timeout, maxRetries);
    }
}
