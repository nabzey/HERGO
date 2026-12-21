package com.hergo.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePasswordRequest(
    @NotBlank(message = "Mot de passe actuel requis") String currentPassword,
    @NotBlank @Size(min = 8, message = "Nouveau mot de passe minimum 8 caractères") String newPassword
) {}
