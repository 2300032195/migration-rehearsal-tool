package com.example.rehearsal.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/rehearsals")
public class RehearsalController {
    private final RehearsalService service;

    public RehearsalController(RehearsalService service) {
        this.service = service;
    }

    /** The X-Rehearsal-Client header may have any value; it blocks cross-site form submissions. */
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<Map<String, Object>> submit(
            @RequestHeader("X-Rehearsal-Client") String client,
            @RequestParam("migration") MultipartFile migration,
            @RequestParam(value = "workload", required = false) MultipartFile workload) throws IOException {
        String workloadSql = workload == null ? "" : new String(workload.getBytes(), StandardCharsets.UTF_8);
        long id = service.submit(new String(migration.getBytes(), StandardCharsets.UTF_8), workloadSql);
        Map<String, Object> body = Map.of("id", id, "status", "QUEUED", "statusUrl", "/api/rehearsals/" + id);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(body);
    }

    @GetMapping
    public List<RunSummary> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public RunDetail get(@PathVariable long id) {
        return service.get(id);
    }
}
