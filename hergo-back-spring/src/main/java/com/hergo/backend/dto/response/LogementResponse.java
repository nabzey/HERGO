package com.hergo.backend.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record LogementResponse(
    Long id,
    String titre,
    String description,
    Double prixJour,
    Integer capacite,
    String adresse,
    String ville,
    String pays,
    Double longitude,
    Double latitude,
    String statut,
    Long idProprietaire,
    UserSummary proprietaire,
    List<ImageResponse> images,
    List<EquipementResponse> equipements,
    List<EspaceResponse> espaces,
    Double rating,
    Integer reviewCount,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
