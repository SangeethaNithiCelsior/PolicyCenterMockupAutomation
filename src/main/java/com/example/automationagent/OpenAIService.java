package com.example.automationagent;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class OpenAIService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String DEFAULT_API_BASE = "https://api.openai.com/v1";

    private final String apiKey;
    private final String apiBase;
    private final String model;
    private final HttpClient httpClient;

    private OpenAIService(String apiKey, String apiBase, String model) {
        this.apiKey = apiKey;
        this.apiBase = apiBase;
        this.model = model;
        this.httpClient = HttpClient.newHttpClient();
    }

    public static Optional<OpenAIService> createFromEnvironment() {
        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            return Optional.empty();
        }
        String apiBase = System.getenv("OPENAI_API_BASE");
        if (apiBase == null || apiBase.isEmpty()) {
            apiBase = DEFAULT_API_BASE;
        }
        String model = System.getenv("OPENAI_MODEL");
        if (model == null || model.isEmpty()) {
            model = "gpt-4o-mini";
        }
        return Optional.of(new OpenAIService(apiKey, apiBase, model));
    }

    public String generateAutomationScript(String prompt) throws IOException, InterruptedException {
        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("messages", List.of(message));
        requestBody.put("temperature", 0.2);

        String body = OBJECT_MAPPER.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiBase + "/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() / 100 != 2) {
            throw new IOException("OpenAI API error: " + response.statusCode() + " " + response.body());
        }

        Map<String, Object> responseMap = OBJECT_MAPPER.readValue(response.body(), new TypeReference<>() {});
        List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IOException("OpenAI response did not contain choices");
        }

        Map<String, Object> messageMap = (Map<String, Object>) choices.get(0).get("message");
        if (messageMap == null) {
            throw new IOException("OpenAI response did not contain a message");
        }

        String content = Optional.ofNullable((String) messageMap.get("content")).orElse("");
        return cleanResponse(content);
    }

    private String cleanResponse(String content) {
        if (content == null) {
            return "";
        }

        String cleaned = content.trim();

        // Strip markdown code fences if present.
        if (cleaned.contains("```")) {
            int startFence = cleaned.indexOf("```");
            int endFence = cleaned.indexOf("```", startFence + 3);
            if (startFence >= 0 && endFence > startFence) {
                String inner = cleaned.substring(startFence + 3, endFence).trim();
                // Remove optional language marker after opening fence.
                if (inner.startsWith("java")) {
                    inner = inner.substring(4).trim();
                }
                cleaned = inner;
            }
        }

        // Remove text before the package declaration if the response includes prose.
        int packageIndex = cleaned.indexOf("package ");
        if (packageIndex > 0) {
            cleaned = cleaned.substring(packageIndex).trim();
        }

        // Remove trailing explanation if present after the closing brace.
        int endOfClass = cleaned.lastIndexOf('}');
        if (endOfClass >= 0 && endOfClass < cleaned.length() - 1) {
            cleaned = cleaned.substring(0, endOfClass + 1).trim();
        }

        return cleaned;
    }
}
