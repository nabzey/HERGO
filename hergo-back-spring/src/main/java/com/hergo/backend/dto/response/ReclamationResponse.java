package com.hergo.backend.dto.response;

import java.time.LocalDateTime;

public record ReclamationResponse(
    Long id,
    Long idLogement,
    Long idVoyageur,
    String sujet,
    String description,
    String statut,
    String status,
    String titre,
    String ville,
    String pays,
    UserSummary voyageur,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
