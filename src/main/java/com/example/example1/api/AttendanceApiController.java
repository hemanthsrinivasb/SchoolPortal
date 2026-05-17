package com.example.example1.api;

import com.example.example1.model.Attendance;
import com.example.example1.service.AttendanceService;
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
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
@Tag(name = "Attendance", description = "Student attendance tracking")
@SecurityRequirement(name = "bearerAuth")
public class AttendanceApiController {

    private final AttendanceService attendanceService;

    @PostMapping("/mark")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Mark attendance for a student (Admin only)")
    public ResponseEntity<Attendance> markAttendance(
            @RequestParam Integer studentId,
            @RequestParam Integer courseId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam Attendance.AttendanceStatus status) {
        return ResponseEntity.ok(attendanceService.markAttendance(studentId, courseId, date, status));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Get all attendance records for a student")
    public ResponseEntity<List<Attendance>> getStudentAttendance(@PathVariable Integer studentId) {
        return ResponseEntity.ok(attendanceService.getAttendanceForStudent(studentId));
    }

    @GetMapping("/student/{studentId}/summary")
    @Operation(summary = "Get attendance summary (present/absent/percentage) for a student")
    public ResponseEntity<Map<String, Long>> getAttendanceSummary(@PathVariable Integer studentId) {
        return ResponseEntity.ok(attendanceService.getAttendanceSummary(studentId));
    }

    @GetMapping("/range")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all attendance records between two dates (Admin only)")
    public ResponseEntity<List<Attendance>> getAttendanceRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(attendanceService.getAttendanceBetween(from, to));
    }
}
