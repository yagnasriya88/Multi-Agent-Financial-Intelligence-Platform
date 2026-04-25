package com.finai.platform.repository;

import com.finai.platform.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {
    List<Alert> findByRuleIdOrderByTriggeredAtDesc(UUID ruleId);
    List<Alert> findByRuleIdInOrderByTriggeredAtDesc(List<UUID> ruleIds);
    List<Alert> findByReadFalseAndRuleIdIn(List<UUID> ruleIds);
}
