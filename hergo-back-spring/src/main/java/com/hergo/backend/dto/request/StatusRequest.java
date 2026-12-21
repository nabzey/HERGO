package com.hergo.backend.dto.request;

/** Le front envoie selon les écrans "statut" ou "status". */
public record StatusRequest(String statut, String status) {
    public String value() { return statut != null ? statut : status; }
}
