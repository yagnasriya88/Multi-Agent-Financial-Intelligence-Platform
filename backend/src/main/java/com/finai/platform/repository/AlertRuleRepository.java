package com.finai.platform.repository;

import com.finai.platform.entity.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AlertRuleRepository extends JpaRepository<AlertRule, UUID> {
    List<AlertRule> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<AlertRule> findByActiveTrue();
}
