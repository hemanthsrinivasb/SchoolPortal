package com.example.example1.api;

import com.example.example1.dto.AuthRequest;
import com.example.example1.dto.AuthResponse;
import com.example.example1.dto.RegisterRequest;
import com.example.example1.model.Person;
import com.example.example1.repository.PersonRepository;
import com.example.example1.repository.RolesRepository;
import com.example.example1.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register and login for REST API access")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final PersonRepository personRepository;
    private final RolesRepository rolesRepository;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    @Operation(summary = "Login and receive a JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        UserDetails userDetails = (UserDetails) auth.getPrincipal();
        String token = jwtUtil.generateToken(userDetails.getUsername());
        Person person = personRepository.readByEmail(request.email());
        return ResponseEntity.ok(new AuthResponse(
                token, person.getName(), person.getEmail(),
                person.getRoles().getRoleName()));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new student account")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        if (personRepository.readByEmail(request.email()) != null) {
            return ResponseEntity.badRequest().build();
        }
        Person person = new Person();
        person.setName(request.name());
        person.setEmail(request.email());
        person.setConfirmEmail(request.email());
        person.setPwd(passwordEncoder.encode(request.password()));
        person.setConfirmPwd(request.password()); // transient — not persisted
        person.setMobileNumber(request.mobileNumber() != null ? request.mobileNumber() : "0000000000");
        person.setRoles(rolesRepository.getByRoleName("STUDENT"));
        personRepository.save(person);

        String token = jwtUtil.generateToken(person.getEmail());
        return ResponseEntity.ok(new AuthResponse(token, person.getName(), person.getEmail(), "STUDENT"));
    }
}
