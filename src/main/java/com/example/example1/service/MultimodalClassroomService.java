package com.example.example1.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MultimodalClassroomService {

    private final ChatClient chatClient;
    private final RestTemplate restTemplate;

    @Value("${campus.ai.service.url:http://localhost:8060}")
    private String campusAiServiceUrl;

    // ── OCR: image → raw text + structured notes ──────────────────────────────
    public Map<String, String> extractAndStructureNotes(MultipartFile image, String subject) {
        String rawText = callOcr(image);

        String structured;
        try {
            String prompt = """
                    Convert this OCR-extracted text from a %s class into clean, structured Markdown notes.
                    Include: headings, bullet points for key concepts, and a "Key Definitions" section.
                    OCR Text:
                    %s
                    """.formatted(subject != null ? subject : "class", rawText);
            structured = chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.warn("AI structuring failed: {}", e.getMessage());
            structured = rawText;
        }

        return Map.of("rawText", rawText, "structuredNotes", structured);
    }

    // ── Audio: audio file → transcript + AI lecture summary ──────────────────
    public Map<String, Object> summarizeLecture(MultipartFile audio) {
        Map<String, Object> transcriptResult = callSummarizeAudio(audio);
        String transcript = (String) transcriptResult.getOrDefault("transcript", "");
        double duration   = ((Number) transcriptResult.getOrDefault("duration", 0)).doubleValue();

        String summary; String keyPoints; String reviewQuestions;
        try {
            String prompt = """
                    Summarize this lecture transcript into:
                    1. KEY_POINTS: 3-5 bullet points of the main ideas
                    2. MAIN_CONCEPTS: the 3 most important concepts explained in one sentence each
                    3. REVIEW_QUESTIONS: 5 review questions to test understanding

                    Transcript:
                    %s
                    """.formatted(transcript);
            String ai = chatClient.prompt().user(prompt).call().content();
            summary         = extractSection(ai, "KEY_POINTS");
            keyPoints       = extractSection(ai, "MAIN_CONCEPTS");
            reviewQuestions = extractSection(ai, "REVIEW_QUESTIONS");
        } catch (Exception e) {
            summary = transcript.length() > 200 ? transcript.substring(0, 200) + "…" : transcript;
            keyPoints = "";
            reviewQuestions = "";
        }

        return Map.of(
                "transcript",       transcript,
                "durationSeconds",  duration,
                "keyPoints",        summary,
                "mainConcepts",     keyPoints,
                "reviewQuestions",  reviewQuestions
        );
    }

    // ── Internal: call campus-ai-service /ocr ─────────────────────────────────
    private String callOcr(MultipartFile image) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", namedResource(image));
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    campusAiServiceUrl + "/ocr", request, Map.class);
            return (String) response.getBody().getOrDefault("rawText", "");
        } catch (Exception e) {
            log.warn("OCR service unavailable: {}", e.getMessage());
            return "[OCR service unavailable]";
        }
    }

    // ── Internal: call campus-ai-service /summarize-audio ────────────────────
    @SuppressWarnings("unchecked")
    private Map<String, Object> callSummarizeAudio(MultipartFile audio) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", namedResource(audio));
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    campusAiServiceUrl + "/summarize-audio", request, Map.class);
            return response.getBody() != null ? response.getBody() : Map.of();
        } catch (Exception e) {
            log.warn("Audio service unavailable: {}", e.getMessage());
            return Map.of("transcript", "", "duration", 0);
        }
    }

    private ByteArrayResource namedResource(MultipartFile file) throws Exception {
        byte[] bytes = file.getBytes();
        String name  = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
        return new ByteArrayResource(bytes) {
            @Override public String getFilename() { return name; }
        };
    }

    private String extractSection(String text, String header) {
        int idx = text.indexOf(header + ":");
        if (idx < 0) return text;
        int nextSection = text.indexOf("\n\n", idx + header.length() + 1);
        return nextSection > 0
                ? text.substring(idx + header.length() + 1, nextSection).trim()
                : text.substring(idx + header.length() + 1).trim();
    }
}
