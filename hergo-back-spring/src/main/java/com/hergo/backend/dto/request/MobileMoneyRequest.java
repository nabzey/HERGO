package com.hergo.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record MobileMoneyRequest(
    @NotNull(message = "Réservation requise") Long reservationId,
    @NotNull @Positive(message = "Montant invalide") Double amount,
    @NotBlank(message = "Méthode requise") String method,
    @NotBlank @Pattern(regexp = "^\\+?[0-9 ]{7,15}$", message = "Numéro de téléphone invalide") String phoneNumber
) {}
