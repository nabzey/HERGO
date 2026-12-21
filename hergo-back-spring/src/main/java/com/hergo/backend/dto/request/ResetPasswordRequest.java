package com.hergo.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @NotBlank @Email String email,
    @NotBlank(message = "OTP requis") String otp,
    @NotBlank @Size(min = 8, message = "Mot de passe minimum 8 caractères") String newPassword
) {}
