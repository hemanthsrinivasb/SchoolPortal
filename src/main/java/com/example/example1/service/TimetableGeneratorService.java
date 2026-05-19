package com.example.example1.service;

import com.example.example1.model.*;
import com.example.example1.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TimetableGeneratorService {

    private final ChatClient chatClient;
    private final CoursesRepository coursesRepository;
    private final FacultyRepository facultyRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final RoomRepository roomRepository;
    private final TimetableRepository timetableRepository;

    public List<Map<String, Object>> generateTimetable(List<Integer> courseIds, String semester) {
        List<Course> courses = courseIds.stream()
                .map(id -> coursesRepository.findById(id).orElse(null))
                .filter(Objects::nonNull).toList();

        List<Faculty> faculties  = facultyRepository.findAll();
        List<Room>    rooms      = roomRepository.findAll();

        StringBuilder ctx = new StringBuilder("Courses:\n");
        courses.forEach(c -> ctx.append("- ").append(c.getName()).append(" (ID: ").append(c.getCourseId()).append(")\n"));

        ctx.append("\nFaculty:\n");
        faculties.forEach(f -> {
            ctx.append("- ").append(f.getName()).append(" (dept: ").append(f.getDepartment()).append(")\n");
            availabilityRepository.findByFaculty(f).forEach(a ->
                ctx.append("  Available: ").append(a.getDayOfWeek()).append(" ").append(a.getStartTime()).append("-").append(a.getEndTime()).append("\n"));
        });

        ctx.append("\nRooms:\n");
        rooms.forEach(r -> ctx.append("- ").append(r.getRoomNumber()).append(" (cap: ").append(r.getCapacity()).append(")\n"));

        String prompt = ctx + """

                Each course needs 3 sessions per week (1 hour each).
                Time slots: 09:00, 10:00, 11:00, 13:00, 14:00, 15:00, 16:00
                Days: MON, TUE, WED, THU, FRI

                Return ONLY a JSON array (no markdown):
                [
                  {
                    "courseId": 1,
                    "courseName": "...",
                    "day": "MON",
                    "startTime": "09:00",
                    "endTime": "10:00",
                    "room": "101",
                    "faculty": "Dr. Smith"
                  }
                ]
                Ensure no room or faculty conflicts at the same time slot.
                """;

        List<Map<String, Object>> entries = parseScheduleJson(callAI(prompt));

        for (Map<String, Object> entry : entries) {
            try {
                int cid = Integer.parseInt(entry.getOrDefault("courseId", "0").toString());
                Course course = coursesRepository.findById(cid).orElse(null);
                if (course == null) continue;
                Timetable t = new Timetable();
                t.setCourse(course);
                t.setDayOfWeek(Timetable.DayOfWeek.valueOf(entry.get("day").toString().toUpperCase()));
                t.setStartTime(LocalTime.parse(entry.get("startTime").toString()));
                t.setEndTime(LocalTime.parse(entry.get("endTime").toString()));
                t.setRoom(entry.getOrDefault("room", "TBD").toString());
                t.setTeacherName(entry.getOrDefault("faculty", "TBD").toString());
                timetableRepository.save(t);
            } catch (Exception e) {
                log.warn("Could not save timetable entry: {}", e.getMessage());
            }
        }
        return entries;
    }

    public List<Map<String, Object>> validateTimetable(List<Map<String, Object>> entries) {
        List<Map<String, Object>> conflicts = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            for (int j = i + 1; j < entries.size(); j++) {
                Map<String, Object> a = entries.get(i), b = entries.get(j);
                boolean sameSlot = Objects.equals(a.get("day"), b.get("day"))
                        && Objects.equals(a.get("startTime"), b.get("startTime"));
                if (!sameSlot) continue;
                boolean roomConflict    = !str(a, "room").isBlank()    && Objects.equals(a.get("room"),    b.get("room"));
                boolean facultyConflict = !str(a, "faculty").isBlank() && Objects.equals(a.get("faculty"), b.get("faculty"));
                if (roomConflict || facultyConflict) {
                    conflicts.add(Map.of(
                            "type",   roomConflict ? "Room Conflict" : "Faculty Conflict",
                            "entry1", str(a, "courseName"),
                            "entry2", str(b, "courseName"),
                            "day",    str(a, "day"),
                            "time",   str(a, "startTime")
                    ));
                }
            }
        }
        return conflicts;
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private String callAI(String prompt) {
        try {
            String r = chatClient.prompt().user(prompt).call().content();
            if (r != null && r.startsWith("```")) r = r.replaceAll("```[a-z]*\\s*", "").replaceAll("```\\s*", "").trim();
            return r != null ? r : "[]";
        } catch (Exception e) {
            log.warn("Timetable AI failed: {}", e.getMessage());
            return "[]";
        }
    }

    private List<Map<String, Object>> parseScheduleJson(String json) {
        List<Map<String, Object>> entries = new ArrayList<>();
        int start = json.indexOf('['), end = json.lastIndexOf(']');
        if (start < 0 || end < 0) return entries;
        String[] parts = json.substring(start + 1, end).split("\\},\\s*\\{");
        for (String part : parts) {
            if (!part.startsWith("{")) part = "{" + part;
            if (!part.endsWith("}")) part = part + "}";
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("courseId",   extractField(part, "courseId"));
            entry.put("courseName", extractField(part, "courseName"));
            entry.put("day",        extractField(part, "day"));
            entry.put("startTime",  extractField(part, "startTime"));
            entry.put("endTime",    extractField(part, "endTime"));
            entry.put("room",       extractField(part, "room"));
            entry.put("faculty",    extractField(part, "faculty"));
            if (!entry.get("day").toString().isBlank()) entries.add(entry);
        }
        return entries;
    }

    private String extractField(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return "";
        int colon = json.indexOf(':', idx + key.length());
        if (colon < 0) return "";
        String rest = json.substring(colon + 1).trim();
        if (rest.startsWith("\"")) {
            int end = 1;
            while (end < rest.length() && rest.charAt(end) != '"') end++;
            return rest.substring(1, end);
        }
        return rest.split("[,}\\s]")[0].trim();
    }

    private String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v != null ? v.toString() : "";
    }
}
