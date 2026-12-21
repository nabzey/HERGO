package com.hergo.backend.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/** Favori aplati avec les informations du logement, comme l'attend la page des favoris. */
public record FavoriResponse(
    Long id,
    Long idLogement,
    String titre,
    String ville,
    String pays,
    Double prixJour,
    List<ImageResponse> images,
    LocalDateTime createdAt
) {}
