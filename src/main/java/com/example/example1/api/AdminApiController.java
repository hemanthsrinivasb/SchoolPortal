package com.example.example1.api;

import com.example.example1.event.CampusEventConsumer;
import com.example.example1.model.Contact;
import com.example.example1.repository.ContactRepository;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.HolidayRepository;
import com.example.example1.repository.PersonRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Admin-only management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AdminApiController {

    private final ContactRepository contactRepository;
    private final PersonRepository personRepository;
    private final CoursesRepository coursesRepository;
    private final HolidayRepository holidayRepository;
    private final CampusEventConsumer eventConsumer;

    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get real-time dashboard statistics")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        long totalStudents = personRepository.count();
        long openContacts = contactRepository.findByStatus("OPEN").spliterator().getExactSizeIfKnown();
        long totalCourses = coursesRepository.count();
        long totalHolidays = holidayRepository.count();

        return ResponseEntity.ok(Map.of(
                "totalStudents", totalStudents,
                "openContactMessages", openContacts,
                "totalCourses", totalCourses,
                "totalHolidays", totalHolidays));
    }

    @GetMapping("/contacts")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all open contact messages")
    public ResponseEntity<Iterable<Contact>> getOpenContacts() {
        return ResponseEntity.ok(contactRepository.findByStatus("OPEN"));
    }

    @PatchMapping("/contacts/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Mark a contact message as closed")
    public ResponseEntity<Void> closeContact(@PathVariable int id) {
        contactRepository.findById(id).ifPresent(c -> {
            c.setStatus("CLOSE");
            contactRepository.save(c);
        });
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/students")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all registered students")
    public ResponseEntity<?> getStudents() {
        return ResponseEntity.ok(personRepository.findAll().stream()
                .map(p -> Map.of("id", p.getPersonId(), "name", p.getName(),
                        "email", p.getEmail(), "role", p.getRoles().getRoleName()))
                .toList());
    }

    @GetMapping("/event-stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Live Kafka event counters (attendance, grades, submissions today)")
    public ResponseEntity<Map<String, Object>> getEventStats() {
        return ResponseEntity.ok(Map.of("events", eventConsumer.getEventStats()));
    }
}
