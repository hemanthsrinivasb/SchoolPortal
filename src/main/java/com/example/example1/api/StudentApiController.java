package com.example.example1.api;

import com.example.example1.model.Course;
import com.example.example1.model.Holiday;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.HolidayRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Student", description = "Public and student-accessible resources")
public class StudentApiController {

    private final CoursesRepository coursesRepository;
    private final HolidayRepository holidayRepository;

    @GetMapping("/courses")
    @Operation(summary = "Get all available courses")
    @Cacheable("courses")
    public ResponseEntity<List<Course>> getCourses() {
        return ResponseEntity.ok(coursesRepository.findByOrderByNameDesc());
    }

    @GetMapping("/holidays")
    @Operation(summary = "Get all holidays")
    @Cacheable("holidays")
    public ResponseEntity<List<Holiday>> getHolidays() {
        return ResponseEntity.ok((List<Holiday>) holidayRepository.findAll());
    }

    @GetMapping("/holidays/{type}")
    @Operation(summary = "Get holidays filtered by type (FESTIVAL or FEDERAL)")
    public ResponseEntity<List<Holiday>> getHolidaysByType(@PathVariable String type) {
        Holiday.Type holidayType = Holiday.Type.valueOf(type.toUpperCase());
        List<Holiday> filtered = ((List<Holiday>) holidayRepository.findAll())
                .stream().filter(h -> h.getType() == holidayType).toList();
        return ResponseEntity.ok(filtered);
    }

    @GetMapping("/attendance/me")
    @Operation(summary = "Get attendance summary for the current student",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<String> getMyAttendance() {
        return ResponseEntity.ok("Use /api/v1/attendance/{studentId}/summary for attendance data");
    }
}
