package com.hergo.backend.dto.response;

/** Informations publiques d'un utilisateur (hôte d'une annonce, auteur d'un avis). */
public record UserSummary(Long id, String firstName, String lastName, String avatar) {}
