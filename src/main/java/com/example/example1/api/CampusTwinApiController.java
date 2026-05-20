package com.example.example1.api;

import com.example.example1.service.CampusTwinService;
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
@RequestMapping("/api/v1/campus-twin")
@RequiredArgsConstructor
@Tag(name = "Campus Twin", description = "Digital twin forecasting for the entire campus")
@SecurityRequirement(name = "bearerAuth")
public class CampusTwinApiController {

    private final CampusTwinService campusTwinService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Full campus twin dashboard (attendance forecast + dropout risk + faculty load)")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(campusTwinService.getCampusTwinDashboard());
    }

    @GetMapping("/forecast/attendance")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Attendance forecast for next N weeks")
    public ResponseEntity<List<Map<String, Object>>> getAttendanceForecast(
            @RequestParam(defaultValue = "2") int weeks) {
        return ResponseEntity.ok(campusTwinService.forecastAttendance(weeks));
    }

    @GetMapping("/forecast/dropout")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Dropout risk forecast per student")
    public ResponseEntity<List<Map<String, Object>>> getDropoutRisk() {
        return ResponseEntity.ok(campusTwinService.forecastDropoutRisk());
    }

    @GetMapping("/forecast/faculty-load")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Faculty weekly load forecast")
    public ResponseEntity<List<Map<String, Object>>> getFacultyLoad() {
        return ResponseEntity.ok(campusTwinService.forecastFacultyLoad());
    }
}
