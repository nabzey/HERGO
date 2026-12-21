package com.hergo.backend.dto.response;

import java.time.LocalDateTime;

/** Profil complet : renvoyé uniquement à l'utilisateur lui-même ou à un administrateur. */
public record UserResponse(
    Long id,
    String firstName,
    String lastName,
    String email,
    String role,
    String status,
    String phone,
    String avatar,
    String ville,
    String pays,
    String bio,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
