package com.ayanda.HealthEaseApi.service;

import com.ayanda.HealthEaseApi.dto.dtoObjects.chatbot.OpenAIRequest;
import com.ayanda.HealthEaseApi.dto.dtoObjects.chatbot.OpenAIResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class OpenAIService {

    private final RestTemplate restTemplate;

    private final String apiKey;

    public OpenAIService(RestTemplate restTemplate, @Value("${openai.api.key}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    public OpenAIResponse getResponse(OpenAIRequest requestBody) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("OpenAI integration is not configured");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<OpenAIRequest> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<OpenAIResponse> response = restTemplate.postForEntity(
                "https://api.openai.com/v1/chat/completions",
                entity,
                OpenAIResponse.class
        );

        return response.getBody();
    }
}
