package com.medical.pancreatic.controller;

import com.medical.pancreatic.service.AiInferenceClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class SystemHealthController {

    private final AiInferenceClient aiInferenceClient;

    public SystemHealthController(AiInferenceClient aiInferenceClient) {
        this.aiInferenceClient = aiInferenceClient;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> aiHealth = aiInferenceClient.checkHealth();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("backend", "UP");
        body.put("timestamp", Instant.now().toString());
        body.put("aiService", aiHealth);
        return ResponseEntity.ok(body);
    }
}

