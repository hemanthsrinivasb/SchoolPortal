package com.example.example1.api;

import com.example.example1.model.Timetable;
import com.example.example1.service.TimetableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/timetable")
@RequiredArgsConstructor
@Tag(name = "Timetable", description = "Class schedule management")
@SecurityRequirement(name = "bearerAuth")
public class TimetableApiController {

    private final TimetableService timetableService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a timetable entry (Admin only)")
    public ResponseEntity<Timetable> addEntry(
            @RequestParam Integer courseId,
            @RequestParam Timetable.DayOfWeek dayOfWeek,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam(required = false) String room,
            @RequestParam(required = false) String teacherName) {
        return ResponseEntity.ok(timetableService.addEntry(courseId, dayOfWeek, startTime, endTime, room, teacherName));
    }

    @GetMapping
    @Operation(summary = "Get the full timetable ordered by day and time")
    public ResponseEntity<List<Timetable>> getFullTimetable() {
        return ResponseEntity.ok(timetableService.getFullTimetable());
    }

    @GetMapping("/day/{day}")
    @Operation(summary = "Get timetable entries for a specific day (MON–SUN)")
    public ResponseEntity<List<Timetable>> getByDay(@PathVariable Timetable.DayOfWeek day) {
        return ResponseEntity.ok(timetableService.getByDay(day));
    }

    @GetMapping("/course/{courseId}")
    @Operation(summary = "Get schedule for a specific course")
    public ResponseEntity<List<Timetable>> getByCourse(@PathVariable Integer courseId) {
        return ResponseEntity.ok(timetableService.getByCourse(courseId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a timetable entry (Admin only)")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id) {
        timetableService.deleteEntry(id);
        return ResponseEntity.noContent().build();
    }
}
