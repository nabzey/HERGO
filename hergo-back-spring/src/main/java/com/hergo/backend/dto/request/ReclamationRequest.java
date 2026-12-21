package com.hergo.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReclamationRequest {
    private Long idLogement;
    private Long logementId;
    @NotBlank(message = "Sujet requis")
    @Size(max = 200)
    private String sujet;
    @NotBlank(message = "Description requise")
    @Size(max = 5000)
    private String description;

    public Long resolvedLogementId() { return idLogement != null ? idLogement : logementId; }
}
