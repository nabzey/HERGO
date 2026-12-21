package com.hergo.backend.dto.request;

import jakarta.validation.constraints.NotNull;

public record PaymentIntentRequest(@NotNull(message = "Réservation requise") Long reservationId, String paymentType) {}
