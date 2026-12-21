package com.hergo.backend.controller;

import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUser;

    @GetMapping
    @Operation(summary = "Mes notifications")
    public Map<String, Object> getAll() {
        return Map.of("notifications", notificationService.getAllForUser(currentUser.get().getId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une notification")
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("notification", notificationService.getById(id, currentUser.get().getId()));
    }

    @PutMapping("/read-all")
    @Operation(summary = "Tout marquer comme lu")
    public Map<String, String> markAllAsRead() {
        notificationService.markAllAsRead(currentUser.get().getId());
        return Map.of("message", "Toutes les notifications ont été marquées comme lues");
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Marquer une notification comme lue")
    public Map<String, Object> markAsRead(@PathVariable Long id) {
        return Map.of("message", "Notification marquée comme lue",
            "notification", notificationService.markAsRead(id, currentUser.get().getId()));
    }

    @DeleteMapping("/delete-all")
    @Operation(summary = "Supprimer toutes mes notifications")
    public Map<String, String> deleteAll() {
        notificationService.deleteAll(currentUser.get().getId());
        return Map.of("message", "Toutes les notifications supprimées");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une notification")
    public Map<String, String> delete(@PathVariable Long id) {
        notificationService.delete(id, currentUser.get().getId());
        return Map.of("message", "Notification supprimée");
    }
}
