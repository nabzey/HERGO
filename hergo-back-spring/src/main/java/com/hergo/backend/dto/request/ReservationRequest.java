package com.hergo.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReservationRequest {
    // Alias acceptés : idLogement / logementId, dateDebut / dateArrivee, dateFin / dateDepart
    private Long idLogement;
    private Long logementId;
    private LocalDate dateDebut;
    private LocalDate dateArrivee;
    private LocalDate dateFin;
    private LocalDate dateDepart;

    @NotNull(message = "Nombre de personnes requis")
    @Positive(message = "Le nombre de personnes doit être positif")
    private Integer nombrePersonnes;

    public Long resolvedLogementId() { return idLogement != null ? idLogement : logementId; }
    public LocalDate resolvedDateDebut() { return dateDebut != null ? dateDebut : dateArrivee; }
    public LocalDate resolvedDateFin() { return dateFin != null ? dateFin : dateDepart; }
}
