package com.hergo.backend.controller;

import com.hergo.backend.dto.request.StatusRequest;
import com.hergo.backend.dto.request.UpdateUserRequest;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Toutes les routes /admin/** exigent le rôle ADMIN (SecurityConfig + annotation). */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;
    private final LogementService logementService;
    private final ReservationService reservationService;
    private final ReclamationService reclamationService;
    private final CurrentUserService currentUser;

    @GetMapping("/statistics")
    @Operation(summary = "Indicateurs du tableau de bord")
    public Map<String, Object> statistics() {
        return Map.of("statistics", adminService.getStatistics());
    }

    @GetMapping("/users")
    @Operation(summary = "Lister les utilisateurs")
    public Map<String, Object> users() {
        return Map.of("users", userService.getAll());
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Détail d'un utilisateur")
    public Map<String, Object> user(@PathVariable Long id) {
        return Map.of("user", userService.getById(id));
    }

    @PutMapping("/users/{id}")
    @Operation(summary = "Changer le rôle ou le statut (suspendre, réactiver)")
    public Map<String, Object> updateUser(@PathVariable Long id, @RequestBody UpdateUserRequest request) {
        return Map.of("message", "Utilisateur mis à jour", "user", userService.updateByAdmin(id, request, currentUser.get()));
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Supprimer un utilisateur")
    public Map<String, String> deleteUser(@PathVariable Long id) {
        userService.deleteByAdmin(id, currentUser.get());
        return Map.of("message", "Utilisateur supprimé");
    }

    @GetMapping("/logements")
    @Operation(summary = "Lister toutes les annonces")
    public Map<String, Object> logements() {
        return Map.of("logements", logementService.getAll());
    }

    @PutMapping("/logements/{id}/status")
    @Operation(summary = "Valider ou refuser une annonce")
    public Map<String, Object> updateLogementStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        return Map.of("message", "Statut du logement mis à jour", "logement", logementService.updateStatusByAdmin(id, request.value()));
    }

    @DeleteMapping("/logements/{id}")
    @Operation(summary = "Supprimer une annonce")
    public Map<String, String> deleteLogement(@PathVariable Long id) {
        logementService.deleteByAdmin(id);
        return Map.of("message", "Logement supprimé");
    }

    @GetMapping("/reservations")
    @Operation(summary = "Lister toutes les réservations")
    public Map<String, Object> reservations() {
        return Map.of("reservations", reservationService.getAll());
    }

    @GetMapping("/reclamations")
    @Operation(summary = "Lister les réclamations")
    public Map<String, Object> reclamations() {
        return Map.of("reclamations", reclamationService.getAll());
    }

    @PutMapping("/reclamations/{id}/status")
    @Operation(summary = "Traiter une réclamation")
    public Map<String, Object> updateReclamationStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        return Map.of("message", "Réclamation mise à jour", "reclamation", reclamationService.updateStatus(id, request.value()));
    }

    @DeleteMapping("/reclamations/{id}")
    @Operation(summary = "Supprimer une réclamation")
    public Map<String, String> deleteReclamation(@PathVariable Long id) {
        reclamationService.delete(id);
        return Map.of("message", "Réclamation supprimée");
    }
}
