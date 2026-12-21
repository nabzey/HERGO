package com.hergo.backend.controller;

import com.hergo.backend.dto.request.*;
import com.hergo.backend.dto.response.AuthResponse;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUser;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un compte (VOYAGEUR ou HOTE)")
    @SecurityRequirements
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Se connecter et obtenir un token JWT")
    @SecurityRequirements
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Renouveler le token avec le refresh token")
    @SecurityRequirements
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refreshToken(request.refreshToken());
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    public Map<String, Object> me() {
        return Map.of("user", authService.me(currentUser.get()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Demander un code de réinitialisation par email")
    @SecurityRequirements
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.email());
        return Map.of("message", "Si un compte existe pour cet email, un code de réinitialisation a été envoyé.");
    }

    @PostMapping("/verify-otp")
    @Operation(summary = "Vérifier le code de réinitialisation")
    @SecurityRequirements
    public Map<String, Boolean> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return Map.of("success", authService.verifyOtp(request.email(), request.otp()));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Choisir un nouveau mot de passe avec le code")
    @SecurityRequirements
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.email(), request.otp(), request.newPassword());
        return Map.of("message", "Mot de passe réinitialisé avec succès.");
    }
}
