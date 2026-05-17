package com.example.example1.dto;

public record AuthResponse(
        String token,
        String name,
        String email,
        String role
) {}
