package com.hergo.backend.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * Sert à la création et à la modification d'un logement.
 * Les alias "name" et "prix" sont acceptés pour rester compatible avec le front.
 */
@Data
public class LogementRequest {
    @Size(max = 200)
    private String titre;
    private String name;
    @Size(max = 5000)
    private String description;
    @Positive(message = "Le prix doit être positif")
    private Double prixJour;
    @Positive(message = "Le prix doit être positif")
    private Double prix;
    @Positive(message = "La capacité doit être positive")
    private Integer capacite;
    private String adresse;
    private String ville;
    private String pays;
    @DecimalMin("-180") @DecimalMax("180")
    private Double longitude;
    @DecimalMin("-90") @DecimalMax("90")
    private Double latitude;
    private String statut;
    private List<String> images;
    private List<String> equipements;
    private List<EspaceRequest> espaces;

    public String resolvedTitre() { return titre != null ? titre : name; }
    public Double resolvedPrix() { return prixJour != null ? prixJour : prix; }

    public record EspaceRequest(String nom, String description) {}
}
