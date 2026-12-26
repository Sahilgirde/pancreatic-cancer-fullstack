package com.medical.pancreatic.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medical.pancreatic.dto.AnalysisDtos.AiPredictionResponse;
import com.medical.pancreatic.exception.BadRequestException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.Map;

@Service
public class AiInferenceClient {

    private final RestClient aiRestClient;
    private final ObjectMapper objectMapper;

    public AiInferenceClient(RestClient aiRestClient, ObjectMapper objectMapper) {
        this.aiRestClient = aiRestClient;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> checkHealth() {
        try {
            Map<String, Object> response = aiRestClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return response != null ? response : Map.of("status", "UNKNOWN");
        } catch (Exception ex) {
            return Map.of(
                    "status", "DOWN",
                    "model_ready", false,
                    "error", ex.getMessage() != null ? ex.getMessage() : "AI service unreachable"
            );
        }
    }

    public AiPredictionResponse predict(byte[] imageBytes, String filename, boolean skipValidation) {
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        Map<String, Object> payload = Map.of(
                "image_base64", base64,
                "filename", filename != null ? filename : "scan.png",
                "skip_validation", skipValidation
        );

        try {
            byte[] jsonBytes = objectMapper.writeValueAsBytes(payload);
            AiPredictionResponse response = aiRestClient.post()
                    .uri("/api/v1/predict-base64")
                    .contentType(MediaType.APPLICATION_JSON)
                    .contentLength(jsonBytes.length)
                    .body(jsonBytes)
                    .retrieve()
                    .body(AiPredictionResponse.class);

            if (response == null) {
                throw new BadRequestException("AI inference service returned an empty response");
            }
            return response;
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException(
                    "Python AI inference service is unavailable. Ensure ai-service is running on port 8000. Details: "
                            + ex.getMessage());
        }
    }
}

