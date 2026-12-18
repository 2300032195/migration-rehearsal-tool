package com.example.rehearsal.domain;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RunRepository extends JpaRepository<RehearsalRun, Long> {
    List<RehearsalRun> findTop50ByOrderByIdDesc();

    List<RehearsalRun> findByStatusIn(Collection<RunStatus> statuses);
}
