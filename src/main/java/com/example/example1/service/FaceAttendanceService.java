package com.example.example1.service;

import com.example.example1.model.Attendance;
import com.example.example1.model.Person;
import com.example.example1.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FaceAttendanceService {

    private final RestTemplate restTemplate;
    private final PersonRepository personRepository;
    private final AttendanceService attendanceService;

    @Value("${campus.ai.service.url:http://localhost:8060}")
    private String campusAiServiceUrl;

    // ── Enroll a student's face ───────────────────────────────────────────────
    public Map<String, Object> enrollFace(Integer studentId, MultipartFile image) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("student_id", studentId);
            body.add("file", namedResource(image));
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    campusAiServiceUrl + "/enroll-face", request, Map.class);
            return response.getBody() != null ? response.getBody() : Map.of("success", false);
        } catch (Exception e) {
            log.warn("Face enrollment failed for student {}: {}", studentId, e.getMessage());
            return Map.of("success", false, "error", e.getMessage());
        }
    }

    // ── Recognize face and auto-mark attendance ───────────────────────────────
    @SuppressWarnings("unchecked")
    public Map<String, Object> recognizeAndMarkAttendance(MultipartFile image, LocalDate date, Integer courseId) {
        Map<String, Object> recogResult = callRecognize(image);
        boolean matched  = Boolean.TRUE.equals(recogResult.get("matched"));
        double confidence = matched ? ((Number) recogResult.get("confidence")).doubleValue() : 0;

        if (!matched) {
            return Map.of("recognized", false, "confidence", confidence, "attendanceMarked", false);
        }

        Integer studentId = ((Number) recogResult.get("studentId")).intValue();
        Optional<Person> personOpt = personRepository.findById(studentId);
        if (personOpt.isEmpty()) {
            return Map.of("recognized", false, "error", "Student not found in DB", "attendanceMarked", false);
        }

        Person student = personOpt.get();
        boolean attendanceMarked = false;
        if (courseId != null) {
            try {
                attendanceService.markAttendance(studentId, courseId, date, Attendance.AttendanceStatus.PRESENT);
                attendanceMarked = true;
            } catch (Exception e) {
                log.warn("Could not mark attendance for student {}: {}", studentId, e.getMessage());
            }
        }

        return Map.of(
                "recognized",       true,
                "studentId",        studentId,
                "studentName",      student.getName(),
                "email",            student.getEmail(),
                "confidence",       Math.round(confidence * 100.0) / 100.0,
                "attendanceMarked", attendanceMarked
        );
    }

    // ── Internal: call campus-ai-service /recognize-face ─────────────────────
    @SuppressWarnings("unchecked")
    private Map<String, Object> callRecognize(MultipartFile image) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", namedResource(image));
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    campusAiServiceUrl + "/recognize-face", request, Map.class);
            return response.getBody() != null ? response.getBody() : Map.of("matched", false);
        } catch (Exception e) {
            log.warn("Face recognition service unavailable: {}", e.getMessage());
            return Map.of("matched", false, "confidence", 0);
        }
    }

    private ByteArrayResource namedResource(MultipartFile file) throws Exception {
        byte[] bytes = file.getBytes();
        String name  = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.jpg";
        return new ByteArrayResource(bytes) {
            @Override public String getFilename() { return name; }
        };
    }
}
