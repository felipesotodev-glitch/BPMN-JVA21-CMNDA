package com.bpmn.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/// Punto de salud para monitoreo externo (e.g. Kubernetes, ELB).
@RestController
@RequestMapping("/api/process")
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "BPMN-JVA21-CMNDA",
                "timestamp", Instant.now().toString()));
    }
}
