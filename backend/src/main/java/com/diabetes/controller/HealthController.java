package com.diabetes.controller;

import com.diabetes.service.DiabetesPredictionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final DiabetesPredictionService predictionService;

    public HealthController(DiabetesPredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> status() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "smart-diabetes-backend");
        body.put("timestamp", LocalDateTime.now());
        body.put("mlService", predictionService.getMlHealthStatus());
        return ResponseEntity.ok(body);
    }
}
