package com.example.example1.api;

import com.example.example1.service.AnomalyDetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/anomalies")
@RequiredArgsConstructor
@Tag(name = "Anomaly Detection", description = "AI-powered anomaly detection for grades, attendance, and grading patterns")
@SecurityRequirement(name = "bearerAuth")
public class AnomalyDetectionApiController {

    private final AnomalyDetectionService anomalyDetectionService;

    @PostMapping("/scan")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Manually trigger a full anomaly scan")
    public ResponseEntity<Map<String, Object>> triggerScan() {
        return ResponseEntity.ok(anomalyDetectionService.runFullScan());
    }

    @GetMapping("/reports")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all unresolved anomaly reports (optionally filtered by severity)")
    public ResponseEntity<List<Map<String, Object>>> getReports(
            @RequestParam(required = false) String severity) {
        return ResponseEntity.ok(anomalyDetectionService.getUnresolvedReports(severity));
    }

    @PatchMapping("/reports/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Mark an anomaly report as resolved")
    public ResponseEntity<Map<String, Object>> resolveReport(@PathVariable Long id) {
        return ResponseEntity.ok(anomalyDetectionService.resolveReport(id));
    }
}
