package com.finai.platform.controller;

import com.finai.platform.dto.AlertRuleDTO;
import com.finai.platform.entity.Alert;
import com.finai.platform.entity.AlertRule;
import com.finai.platform.security.JwtTokenProvider;
import com.finai.platform.service.AlertService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping("/rules")
    public ResponseEntity<AlertRule> createRule(
            @Valid @RequestBody AlertRuleDTO dto,
            @RequestHeader("Authorization") String authHeader) {
        UUID userId = extractUserId(authHeader);
        return ResponseEntity.ok(alertService.createRule(dto, userId));
    }

    @GetMapping("/rules")
    public ResponseEntity<List<AlertRule>> getRules(
            @RequestHeader("Authorization") String authHeader) {
        UUID userId = extractUserId(authHeader);
        return ResponseEntity.ok(alertService.getUserRules(userId));
    }

    @GetMapping
    public ResponseEntity<List<Alert>> getAlerts(
            @RequestHeader("Authorization") String authHeader) {
        UUID userId = extractUserId(authHeader);
        return ResponseEntity.ok(alertService.getUserAlerts(userId));
    }

    private UUID extractUserId(String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        return UUID.fromString(jwtTokenProvider.getUserIdFromToken(token));
    }
}
