package com.hergo.backend.dto.response;

import java.util.List;

public record LogementSummary(
    Long id,
    String titre,
    String ville,
    String pays,
    Double prixJour,
    Long idProprietaire,
    List<ImageResponse> images
) {}
