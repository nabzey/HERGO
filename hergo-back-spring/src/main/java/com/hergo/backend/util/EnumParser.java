package com.hergo.backend.util;

import com.hergo.backend.entity.enums.*;
import com.hergo.backend.exception.BusinessException;

import java.text.Normalizer;
import java.util.Map;

/**
 * Convertit les libellés reçus du front (« publié », « en attente », « Hôte »…)
 * en valeurs d'énumération. Une valeur inconnue provoque une erreur 400.
 */
public final class EnumParser {

    private EnumParser() {}

    private static final Map<String, String> ALIASES = Map.ofEntries(
        Map.entry("PUBLIEE", "PUBLIE"),
        Map.entry("REJETEE", "REJETE"),
        Map.entry("CONFIRMEE", "CONFIRME"),
        Map.entry("ANNULEE", "ANNULE"),
        Map.entry("TERMINEE", "TERMINE"),
        Map.entry("RESOLUE", "RESOLU"),
        Map.entry("TRAITEMENT", "EN_TRAITEMENT")
    );

    private static String normalize(String value) {
        String s = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .toUpperCase()
            .replaceAll("[\\s-]+", "_");
        return ALIASES.getOrDefault(s, s);
    }

    public static <E extends Enum<E>> E parse(Class<E> type, String value, String label) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(label + " requis.");
        }
        try {
            return Enum.valueOf(type, normalize(value));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(label + " invalide : " + value);
        }
    }

    public static LogementStatus logementStatus(String v) { return parse(LogementStatus.class, v, "Statut du logement"); }
    public static ReservationStatus reservationStatus(String v) { return parse(ReservationStatus.class, v, "Statut de réservation"); }
    public static ReclamationStatus reclamationStatus(String v) { return parse(ReclamationStatus.class, v, "Statut de réclamation"); }
    public static UserStatus userStatus(String v) { return parse(UserStatus.class, v, "Statut utilisateur"); }
    public static Role role(String v) { return parse(Role.class, v, "Rôle"); }
}
