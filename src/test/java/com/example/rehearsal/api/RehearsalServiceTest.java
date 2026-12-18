package com.example.rehearsal.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.rehearsal.domain.Finding;
import com.example.rehearsal.domain.FindingRepository;
import com.example.rehearsal.domain.MetricRepository;
import com.example.rehearsal.domain.QueryMetric;
import com.example.rehearsal.domain.RehearsalRun;
import com.example.rehearsal.domain.RunRepository;
import com.example.rehearsal.domain.RunStatus;
import com.example.rehearsal.engine.RehearsalEngine;
import com.example.rehearsal.engine.RehearsalReport;
import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Phase;
import com.example.rehearsal.model.QueryResult;
import com.example.rehearsal.model.Severity;
import com.example.rehearsal.model.Verdict;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RehearsalServiceTest {
    @Mock RehearsalEngine engine;
    @Mock RunRepository runs;
    @Mock FindingRepository findings;
    @Mock MetricRepository metrics;

    private RehearsalService service;
    private RehearsalRun saved;

    @BeforeEach
    void setUp() {
        Executor sameThread = Runnable::run; // runs the background job immediately, so tests are simple
        service = new RehearsalService(engine, runs, findings, metrics, sameThread);
    }

    private void stubSaveAndFind() {
        when(runs.save(any(RehearsalRun.class))).thenAnswer(inv -> {
            saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(runs.findById(1L)).thenAnswer(inv -> Optional.of(saved));
    }

    @Test
    void successfulRunStoresVerdictFindingsAndMetrics() throws Exception {
        stubSaveAndFind();
        RehearsalReport report = new RehearsalReport(Verdict.BLOCK,
                List.of(new FindingData("BrokenQuery", Severity.BLOCKER, "m", "s")),
                List.of(new QueryResult(1, "SELECT 1", Phase.BEFORE, 1, 2, "plan", null),
                        new QueryResult(1, "SELECT 1", Phase.AFTER, 0, 0, null, "boom")),
                20, 15);
        when(engine.rehearse("ALTER", "SELECT 1")).thenReturn(report);

        long id = service.submit("ALTER", "SELECT 1");

        assertEquals(1L, id);
        assertEquals(RunStatus.COMPLETED, saved.getStatus());
        assertEquals(Verdict.BLOCK, saved.getVerdict());
        assertEquals(20L, saved.getMigrationMs());
        assertNotNull(saved.getDurationMs());
        verify(findings, times(1)).save(any(Finding.class));
        verify(metrics, times(2)).save(any(QueryMetric.class));
    }

    @Test
    void engineFailureMarksRunFailed() throws Exception {
        stubSaveAndFind();
        when(engine.rehearse(any(), any())).thenThrow(new SQLException("connection refused"));

        service.submit("ALTER", "");

        assertEquals(RunStatus.FAILED, saved.getStatus());
        assertEquals("connection refused", saved.getErrorMessage());
    }

    @Test
    void invalidInputIsRejectedBeforeAnythingIsSaved() {
        doThrow(new IllegalArgumentException("bad")).when(engine).validate(any(), any());

        assertThrows(IllegalArgumentException.class, () -> service.submit("x", ""));
        verify(runs, never()).save(any());
    }

    @Test
    void unknownRunIsNotFound() {
        when(runs.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> service.get(99L));
    }
}
