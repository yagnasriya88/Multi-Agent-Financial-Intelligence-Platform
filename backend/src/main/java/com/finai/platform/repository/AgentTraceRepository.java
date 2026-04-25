package com.finai.platform.repository;

import com.finai.platform.entity.AgentTrace;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AgentTraceRepository extends JpaRepository<AgentTrace, UUID> {
    List<AgentTrace> findByQueryIdOrderByStepOrderAsc(UUID queryId);
    List<AgentTrace> findByTraceIdOrderByStepOrderAsc(UUID traceId);
}
