package com.hergo.backend.dto.response;

import java.time.LocalDateTime;

public record ReviewResponse(
    Long id,
    Long idLogement,
    Long idVoyageur,
    Integer note,
    String commentaire,
    UserSummary voyageur,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
