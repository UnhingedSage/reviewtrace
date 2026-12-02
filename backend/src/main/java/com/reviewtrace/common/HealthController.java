package com.reviewtrace.common;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final DatabaseHealthService database;

    public HealthController(DatabaseHealthService database) {
        this.database = database;
    }

    @GetMapping("/api/v1/health")
    public ResponseEntity<Map<String, String>> health() {
        boolean up = database.isAvailable();
        return ResponseEntity.status(up ? 200 : 503).body(Map.of(
            "application", "reviewtrace", "status", up ? "UP" : "DOWN"));
    }
}
