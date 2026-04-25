package com.finai.platform.service;

import com.finai.platform.dto.AlertRuleDTO;
import com.finai.platform.entity.Alert;
import com.finai.platform.entity.AlertRule;
import com.finai.platform.repository.AlertRepository;
import com.finai.platform.repository.AlertRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final AlertRuleRepository alertRuleRepository;
    private final AlertRepository alertRepository;

    public AlertRule createRule(AlertRuleDTO dto, UUID userId) {
        AlertRule rule = AlertRule.builder()
                .userId(userId)
                .name(dto.getName())
                .description(dto.getDescription())
                .condition(dto.getCondition())
                .active(true)
                .build();
        return alertRuleRepository.save(rule);
    }

    public List<AlertRule> getUserRules(UUID userId) {
        return alertRuleRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Alert> getUserAlerts(UUID userId) {
        List<AlertRule> rules = alertRuleRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<UUID> ruleIds = rules.stream().map(AlertRule::getId).toList();
        if (ruleIds.isEmpty()) return List.of();
        return alertRepository.findByRuleIdInOrderByTriggeredAtDesc(ruleIds);
    }

    public void triggerAlert(UUID ruleId, Map<String, Object> evidence) {
        Alert alert = Alert.builder()
                .ruleId(ruleId)
                .evidence(evidence)
                .read(false)
                .build();
        alertRepository.save(alert);
        log.info("[Alert] Triggered alert for rule: {}", ruleId);
    }

    public void evaluateRules(String documentContent, String ticker, Map<String, Object> newsData) {
        List<AlertRule> activeRules = alertRuleRepository.findByActiveTrue();
        for (AlertRule rule : activeRules) {
            Map<String, Object> condition = rule.getCondition();
            String keyword = (String) condition.getOrDefault("keyword", "");
            String sentimentFilter = (String) condition.getOrDefault("sentiment", "");

            boolean keywordMatch = !keyword.isEmpty() &&
                    documentContent.toLowerCase().contains(keyword.toLowerCase());
            boolean sentimentMatch = sentimentFilter.isEmpty() ||
                    sentimentFilter.equalsIgnoreCase((String) newsData.getOrDefault("sentiment", ""));

            if (keywordMatch && sentimentMatch) {
                Map<String, Object> evidence = new HashMap<>();
                evidence.put("keyword", keyword);
                evidence.put("ticker", ticker);
                evidence.put("newsData", newsData);
                evidence.put("matchType", "keyword+sentiment");
                triggerAlert(rule.getId(), evidence);
            }
        }
    }
}
