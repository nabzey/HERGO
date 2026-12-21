package com.hergo.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @Size(max = 100) String firstName,
    @Size(max = 100) String lastName,
    @Email(message = "Email invalide") String email,
    String phone,
    String avatar,
    String ville,
    String pays,
    @Size(max = 2000) String bio
) {}
