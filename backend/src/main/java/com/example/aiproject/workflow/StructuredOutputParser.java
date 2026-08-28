package com.example.aiproject.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

@Service
public class StructuredOutputParser {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public JsonNode parse(String output) {
        if (output == null || output.isBlank()) {
            throw new StructuredOutputException("结构化输出为空", null);
        }
        var normalized = output.trim();
        if (normalized.startsWith("```") && normalized.endsWith("```")) {
            var firstLineEnd = normalized.indexOf('\n');
            normalized = firstLineEnd >= 0
                    ? normalized.substring(firstLineEnd + 1, normalized.length() - 3).trim()
                    : normalized.substring(3, normalized.length() - 3).trim();
        }
        try {
            var node = objectMapper.readTree(normalized);
            if (node == null || (!node.isObject() && !node.isArray())) {
                throw new StructuredOutputException("结构化输出必须是 JSON 对象或数组", null);
            }
            return node;
        } catch (StructuredOutputException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new StructuredOutputException("结构化输出无法解析", exception);
        }
    }
}
