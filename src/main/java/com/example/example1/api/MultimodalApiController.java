package com.example.example1.api;

import com.example.example1.service.FaceAttendanceService;
import com.example.example1.service.MultimodalClassroomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/multimodal")
@RequiredArgsConstructor
@Tag(name = "Multimodal", description = "OCR, face recognition attendance, and audio lecture summarization")
@SecurityRequirement(name = "bearerAuth")
public class MultimodalApiController {

    private final MultimodalClassroomService multimodalService;
    private final FaceAttendanceService faceAttendanceService;

    // ── Phase 10A: Classroom Multimodal ──────────────────────────────────────

    @PostMapping(value = "/extract-notes", consumes = "multipart/form-data")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "OCR image → extract and structure class notes")
    public ResponseEntity<Map<String, String>> extractNotes(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String subject) {
        return ResponseEntity.ok(multimodalService.extractAndStructureNotes(file, subject));
    }

    @PostMapping(value = "/summarize-lecture", consumes = "multipart/form-data")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Audio file → lecture summary, key points, review questions")
    public ResponseEntity<Map<String, Object>> summarizeLecture(
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(multimodalService.summarizeLecture(file));
    }

    // ── Phase 10B: Face Recognition Attendance ────────────────────────────────

    @PostMapping(value = "/face/enroll", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Enroll a student's face for automatic attendance recognition")
    public ResponseEntity<Map<String, Object>> enrollFace(
            @RequestParam Integer studentId,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(faceAttendanceService.enrollFace(studentId, file));
    }

    @PostMapping(value = "/face/scan", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Scan a face image → recognize student and mark attendance")
    public ResponseEntity<Map<String, Object>> scanFace(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer courseId) {
        LocalDate attendanceDate = date != null ? date : LocalDate.now();
        return ResponseEntity.ok(faceAttendanceService.recognizeAndMarkAttendance(file, attendanceDate, courseId));
    }
}
