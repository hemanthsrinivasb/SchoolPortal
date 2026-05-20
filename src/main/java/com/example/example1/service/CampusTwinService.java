package com.example.example1.service;

import com.example.example1.model.Attendance;
import com.example.example1.model.Person;
import com.example.example1.model.Timetable;
import com.example.example1.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampusTwinService {

    private final AttendanceRepository attendanceRepository;
    private final GradeRepository gradeRepository;
    private final PersonRepository personRepository;
    private final TimetableRepository timetableRepository;
    private final FacultyRepository facultyRepository;
    private final ChatClient chatClient;

    public Map<String, Object> getCampusTwinDashboard() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("attendanceForecast", forecastAttendance(2));
        result.put("dropoutRisk",        forecastDropoutRisk());
        result.put("facultyLoad",        forecastFacultyLoad());
        result.put("generatedAt",        LocalDateTime.now().toString());
        return result;
    }

    public List<Map<String, Object>> forecastAttendance(int weeksAhead) {
        // Gather last 4 weeks of attendance by day-of-week
        LocalDate today   = LocalDate.now();
        LocalDate from    = today.minusWeeks(4);
        List<Attendance> records = attendanceRepository.findByDateBetween(from, today);

        // Compute attendance rate per day of week
        Map<DayOfWeek, List<Attendance>> byDay = records.stream()
                .collect(Collectors.groupingBy(a -> a.getDate().getDayOfWeek()));

        Map<DayOfWeek, Double> dayRates = new LinkedHashMap<>();
        for (DayOfWeek dow : DayOfWeek.values()) {
            List<Attendance> dayRecords = byDay.getOrDefault(dow, Collections.emptyList());
            if (dayRecords.isEmpty()) { dayRates.put(dow, 85.0); continue; }
            long present = dayRecords.stream().filter(a -> "PRESENT".equals(a.getStatus().name())).count();
            dayRates.put(dow, Math.round((double) present / dayRecords.size() * 100 * 10.0) / 10.0);
        }

        String trendData = dayRates.entrySet().stream()
                .map(e -> e.getKey().name() + ": " + e.getValue() + "%")
                .collect(Collectors.joining(", "));

        List<Map<String, Object>> forecast = new ArrayList<>();
        try {
            String prompt = """
                    Historical attendance rates by day of week (last 4 weeks): %s

                    Predict attendance for each of the next %d weeks.
                    Consider typical patterns: lower on Mondays/Fridays, higher mid-week.
                    Return as JSON array ONLY (no markdown, no explanation):
                    [{"week": 1, "predictedAttendancePct": 87.5, "confidenceInterval": 3.2}, ...]
                    """.formatted(trendData, weeksAhead);
            String raw = chatClient.prompt().user(prompt).call().content();
            forecast = parseJsonArray(raw);
        } catch (Exception e) {
            log.warn("Attendance forecast AI failed: {}", e.getMessage());
        }
        if (forecast.isEmpty()) {
            for (int w = 1; w <= weeksAhead; w++) {
                double avg = dayRates.values().stream().mapToDouble(Double::doubleValue).average().orElse(80);
                forecast.add(Map.of("week", w, "predictedAttendancePct", Math.round(avg * 10.0) / 10.0, "confidenceInterval", 5.0));
            }
        }
        return forecast;
    }

    public List<Map<String, Object>> forecastDropoutRisk() {
        List<Person> students = personRepository.findAll().stream()
                .filter(p -> p.getRoles() != null && "STUDENT".equals(p.getRoles().getRoleName()))
                .toList();

        List<Map<String, Object>> results = new ArrayList<>();
        for (Person student : students) {
            Double avgPct = gradeRepository.averagePercentageByStudent(student);
            long present  = attendanceRepository.countPresentByStudent(student);
            long total    = attendanceRepository.countTotalByStudent(student);
            double att    = total > 0 ? (double) present / total * 100 : 100;
            double grade  = avgPct != null ? avgPct : 100;

            String riskLevel = computeDropoutRisk(grade, att);
            String indicators = buildIndicators(grade, att);

            results.add(Map.of(
                    "studentId",    student.getPersonId(),
                    "studentName",  student.getName(),
                    "email",        student.getEmail(),
                    "riskLevel",    riskLevel,
                    "keyIndicators", indicators,
                    "avgGrade",     Math.round(grade * 10.0) / 10.0,
                    "attendance",   Math.round(att   * 10.0) / 10.0
            ));
        }

        // Sort by risk level severity
        List<String> order = List.of("HIGH", "MEDIUM", "LOW", "NONE");
        results.sort(Comparator.comparingInt(r -> order.indexOf(r.get("riskLevel").toString())));
        return results;
    }

    public List<Map<String, Object>> forecastFacultyLoad() {
        List<Timetable> entries = timetableRepository.findAllByOrderByDayOfWeekAscStartTimeAsc();

        // Count weekly class-hours per teacher name
        Map<String, Double> teacherHours = new LinkedHashMap<>();
        for (Timetable t : entries) {
            String teacher = t.getTeacherName();
            if (teacher == null || teacher.isBlank()) continue;
            double hours = Duration.between(t.getStartTime(), t.getEndTime()).toMinutes() / 60.0;
            teacherHours.merge(teacher, hours, Double::sum);
        }

        // Compare against faculty maxHoursPerWeek (default 20)
        Map<String, Integer> maxHours = new HashMap<>();
        facultyRepository.findAll().forEach(f -> maxHours.put(f.getName(), f.getMaxHoursPerWeek()));

        List<Map<String, Object>> forecast = new ArrayList<>();
        teacherHours.forEach((teacher, hours) -> {
            int max = maxHours.getOrDefault(teacher, 20);
            double projected = hours * 1.1; // 10% buffer for prep time
            boolean overloaded = projected > max;
            forecast.add(Map.of(
                    "facultyName",    teacher,
                    "currentHours",   Math.round(hours    * 10.0) / 10.0,
                    "projectedHours", Math.round(projected * 10.0) / 10.0,
                    "maxHours",       max,
                    "isOverloaded",   overloaded,
                    "utilization",    Math.round(hours / max * 100)
            ));
        });

        forecast.sort((a, b) -> Double.compare(
                ((Number) b.get("currentHours")).doubleValue(),
                ((Number) a.get("currentHours")).doubleValue()));
        return forecast;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private String computeDropoutRisk(double grade, double att) {
        if (grade < 40 || att < 50) return "HIGH";
        if (grade < 60 || att < 70) return "MEDIUM";
        if (grade < 75 || att < 80) return "LOW";
        return "NONE";
    }

    private String buildIndicators(double grade, double att) {
        List<String> parts = new ArrayList<>();
        if (att < 50)  parts.add("critical attendance (" + Math.round(att) + "%)");
        else if (att < 75) parts.add("low attendance (" + Math.round(att) + "%)");
        if (grade < 40)  parts.add("failing grades (" + Math.round(grade) + "%)");
        else if (grade < 60) parts.add("below-average grades (" + Math.round(grade) + "%)");
        return parts.isEmpty() ? "No significant risk factors" : String.join(", ", parts);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseJsonArray(String raw) {
        try {
            String cleaned = raw.replaceAll("```json", "").replaceAll("```", "").trim();
            int start = cleaned.indexOf('[');
            int end   = cleaned.lastIndexOf(']');
            if (start < 0 || end < 0) return Collections.emptyList();
            String json = cleaned.substring(start, end + 1);

            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(json, List.class);
        } catch (Exception e) {
            log.warn("Failed to parse JSON array: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
