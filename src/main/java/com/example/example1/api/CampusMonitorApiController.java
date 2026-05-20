package com.example.example1.api;

import com.example.example1.service.CampusMonitorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/campus-monitor")
@RequiredArgsConstructor
@Tag(name = "Campus Monitor", description = "Autonomous campus monitoring and interventions")
@SecurityRequirement(name = "bearerAuth")
public class CampusMonitorApiController {

    private final CampusMonitorService campusMonitorService;

    @PostMapping("/interventions/trigger-scan")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Manually trigger the at-risk student scan")
    public ResponseEntity<Map<String, Object>> triggerScan() {
        return ResponseEntity.ok(campusMonitorService.triggerAtRiskScan());
    }

    @GetMapping("/interventions/today")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get today's interventions")
    public ResponseEntity<List<Map<String, Object>>> getTodayInterventions() {
        return ResponseEntity.ok(campusMonitorService.getTodayInterventions());
    }

    @GetMapping("/interventions/student/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get intervention history for a specific student")
    public ResponseEntity<List<Map<String, Object>>> getStudentInterventions(@PathVariable int id) {
        return ResponseEntity.ok(campusMonitorService.getInterventionsForStudent(id));
    }

    @GetMapping("/daily-report")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get interventions for a specific date")
    public ResponseEntity<List<Map<String, Object>>> getDailyReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(campusMonitorService.getInterventionsForDate(date));
    }
}
