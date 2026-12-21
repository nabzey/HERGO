package com.hergo.backend.controller;

import com.hergo.backend.dto.request.ReservationRequest;
import com.hergo.backend.dto.request.StatusRequest;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Tag(name = "Réservations")
public class ReservationController {

    private final ReservationService reservationService;
    private final CurrentUserService currentUser;

    @GetMapping
    @Operation(summary = "Lister les réservations (selon le rôle)")
    public Map<String, Object> getAll() {
        return Map.of("reservations", reservationService.getAllForUser(currentUser.get()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une réservation")
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("reservation", reservationService.getById(id, currentUser.get()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Réserver un logement (refus si chevauchement)")
    public Map<String, Object> create(@Valid @RequestBody ReservationRequest request) {
        return Map.of("message", "Réservation créée", "reservation", reservationService.create(currentUser.get(), request));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Changer le statut (hôte ou admin)")
    public Map<String, Object> updateStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        return Map.of("message", "Statut de la réservation mis à jour",
            "reservation", reservationService.updateStatut(id, request.value(), currentUser.get()));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Annuler une réservation")
    public Map<String, Object> cancel(@PathVariable Long id) {
        return Map.of("message", "Réservation annulée", "reservation", reservationService.cancel(id, currentUser.get()));
    }

    /** Suppression définitive : réservée à l'administrateur (règle dans SecurityConfig). */
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer définitivement (admin)")
    public Map<String, String> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return Map.of("message", "Réservation supprimée");
    }
}
