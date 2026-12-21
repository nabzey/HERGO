package com.hergo.backend.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Les champs "titre", "ville", "firstName" et "lastName" sont aplatis
 * car certains écrans du front les lisent directement sur la réservation.
 */
public record ReservationResponse(
    Long id,
    Long idLogement,
    Long idVoyageur,
    LocalDate dateDebut,
    LocalDate dateFin,
    Integer nombrePersonnes,
    Double prixTotal,
    String statut,
    String titre,
    String ville,
    String firstName,
    String lastName,
    LogementSummary logement,
    UserSummary voyageur,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
