package com.example.example1.api;

import com.example.example1.model.Faculty;
import com.example.example1.model.FacultyAvailability;
import com.example.example1.model.Room;
import com.example.example1.model.Timetable;
import com.example.example1.repository.FacultyAvailabilityRepository;
import com.example.example1.repository.FacultyRepository;
import com.example.example1.repository.RoomRepository;
import com.example.example1.service.TimetableGeneratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai-timetable")
@RequiredArgsConstructor
@Tag(name = "AI Timetable Generator", description = "AI-powered timetable generation with constraint optimization")
public class TimetableGeneratorApiController {

    private final TimetableGeneratorService generatorService;
    private final FacultyRepository facultyRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final RoomRepository roomRepository;

    @PostMapping("/generate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "AI-generate a semester timetable (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> generate(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Integer> courseIds = (List<Integer>) body.getOrDefault("courseIds", List.of());
        String semester = (String) body.getOrDefault("semester", "Fall 2025");
        List<Map<String, Object>> entries   = generatorService.generateTimetable(courseIds, semester);
        List<Map<String, Object>> conflicts = generatorService.validateTimetable(entries);
        return ResponseEntity.ok(Map.of(
                "entries",   entries,
                "conflicts", conflicts,
                "saved",     entries.size(),
                "semester",  semester
        ));
    }

    @PostMapping("/validate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Validate a timetable for conflicts (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> validate(
            @RequestBody List<Map<String, Object>> entries) {
        return ResponseEntity.ok(generatorService.validateTimetable(entries));
    }

    @PostMapping("/faculty")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a faculty member (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Faculty> addFaculty(@RequestBody Map<String, Object> body) {
        Faculty faculty = Faculty.builder()
                .name((String)       body.getOrDefault("name",       ""))
                .email((String)      body.getOrDefault("email",      ""))
                .department((String) body.getOrDefault("department", ""))
                .maxHoursPerWeek(Integer.parseInt(body.getOrDefault("maxHoursPerWeek", "20").toString()))
                .build();
        Faculty saved = facultyRepository.save(faculty);

        // Save availability slots if provided
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> slots = (List<Map<String, Object>>) body.getOrDefault("availability", List.of());
        for (Map<String, Object> slot : slots) {
            try {
                FacultyAvailability avail = FacultyAvailability.builder()
                        .faculty(saved)
                        .dayOfWeek(Timetable.DayOfWeek.valueOf(slot.get("day").toString().toUpperCase()))
                        .startTime(LocalTime.parse(slot.get("startTime").toString()))
                        .endTime(LocalTime.parse(slot.get("endTime").toString()))
                        .build();
                availabilityRepository.save(avail);
            } catch (Exception ignored) {}
        }
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/faculty")
    @Operation(summary = "List all faculty members",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getFaculty() {
        return ResponseEntity.ok(
                facultyRepository.findAll().stream()
                        .map(f -> {
                            List<Map<String, Object>> avail = availabilityRepository.findByFaculty(f).stream()
                                    .map(a -> Map.<String, Object>of(
                                            "day",       a.getDayOfWeek().name(),
                                            "startTime", a.getStartTime().toString(),
                                            "endTime",   a.getEndTime().toString()
                                    )).toList();
                            return Map.<String, Object>of(
                                    "id",               f.getId(),
                                    "name",             f.getName(),
                                    "email",            f.getEmail(),
                                    "department",       f.getDepartment(),
                                    "maxHoursPerWeek",  f.getMaxHoursPerWeek(),
                                    "availability",     avail
                            );
                        }).toList()
        );
    }

    @PostMapping("/rooms")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a room (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Room> addRoom(@RequestBody Map<String, Object> body) {
        Room room = Room.builder()
                .roomNumber((String) body.getOrDefault("roomNumber", ""))
                .capacity(Integer.parseInt(body.getOrDefault("capacity", "30").toString()))
                .hasProjector(Boolean.parseBoolean(body.getOrDefault("hasProjector", "false").toString()))
                .hasLab(Boolean.parseBoolean(body.getOrDefault("hasLab", "false").toString()))
                .build();
        return ResponseEntity.ok(roomRepository.save(room));
    }

    @GetMapping("/rooms")
    @Operation(summary = "List all rooms",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getRooms() {
        return ResponseEntity.ok(
                roomRepository.findAll().stream()
                        .map(r -> Map.<String, Object>of(
                                "id",           r.getId(),
                                "roomNumber",   r.getRoomNumber(),
                                "capacity",     r.getCapacity(),
                                "hasProjector", r.isHasProjector(),
                                "hasLab",       r.isHasLab()
                        )).toList()
        );
    }
}
