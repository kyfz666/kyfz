package com.example.aiproject.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiCompatibleClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiCompatibleClient() {
        this(HttpClient.newHttpClient(), new ObjectMapper());
    }

    OpenAiCompatibleClient(HttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public String complete(ModelConfig config, List<ChatMessage> messages) {
        var apiKey = System.getenv(config.apiKeyEnv());
        if (apiKey == null || apiKey.isBlank()) {
            throw new ModelException("模型 API Key 未配置");
        }
        try {
            var payload = objectMapper.writeValueAsString(Map.of(
                    "model", config.modelName(),
                    "messages", messages,
                    "temperature", 0));
            var request = HttpRequest.newBuilder(endpoint(config.baseUrl()))
                    .timeout(config.timeout())
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            return sendWithRetry(request, config);
        } catch (IOException exception) {
            throw new ModelException("模型请求构造失败", exception);
        }
    }

    private String sendWithRetry(HttpRequest request, ModelConfig config) {
        Exception lastFailure = null;
        for (int attempt = 0; attempt <= config.maxRetries(); attempt++) {
            try {
                var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return content(response.body());
                }
                lastFailure = new ModelException("模型返回 HTTP " + response.statusCode());
                if (response.statusCode() < 500 && response.statusCode() != 429) {
                    break;
                }
            } catch (IOException exception) {
                lastFailure = exception;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new ModelException("模型请求被中断", exception);
            }
            if (attempt < config.maxRetries()) {
                try {
                    Thread.sleep(100L * (1L << attempt));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new ModelException("模型重试被中断", exception);
                }
            }
        }
        throw new ModelException("模型请求失败", lastFailure);
    }

    private String content(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        var content = root.path("choices").path(0).path("message").path("content");
        if (!content.isTextual()) {
            throw new ModelException("模型响应缺少 choices[0].message.content");
        }
        return content.asText();
    }

    private URI endpoint(String baseUrl) {
        var normalized = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return URI.create(normalized.endsWith("/chat/completions") ? normalized : normalized + "/chat/completions");
    }
}
