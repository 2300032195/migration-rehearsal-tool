package com.example.rehearsal.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MetricRepository extends JpaRepository<QueryMetric, Long> {
    List<QueryMetric> findByRunIdOrderByQueryNoAscPhaseAsc(Long runId);
}
