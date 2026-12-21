package com.hergo.backend.dto.request;

import jakarta.validation.constraints.NotNull;

public record FavoriRequest(@NotNull(message = "Logement requis") Long idLogement) {}
