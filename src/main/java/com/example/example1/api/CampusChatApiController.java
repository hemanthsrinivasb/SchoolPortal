package com.example.example1.api;

import com.example.example1.model.Person;
import com.example.example1.repository.PersonRepository;
import com.example.example1.service.CampusChatbotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/campus-chat")
@RequiredArgsConstructor
@Tag(name = "Campus Chatbot", description = "Role-aware AI assistant for students and admins")
@SecurityRequirement(name = "bearerAuth")
public class CampusChatApiController {

    private final CampusChatbotService chatbotService;
    private final PersonRepository personRepository;

    @PostMapping("/message")
    @Operation(summary = "Send a message to the AI campus assistant (returns full response)")
    public ResponseEntity<Map<String, String>> chat(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {

        String message = body.getOrDefault("message", "");
        String pageContext = body.getOrDefault("pageContext", "");
        String role = "GUEST";
        Integer personId = null;

        if (userDetails != null && userDetails.getUsername() != null) {
            Person person = personRepository.readByEmail(userDetails.getUsername());
            if (person != null) {
                role = person.getRoles().getRoleName();
                personId = person.getPersonId();
            }
        }

        String response = chatbotService.chat(message, personId, role, pageContext);

        return ResponseEntity.ok(Map.of("response", response, "role", role));
    }
}
