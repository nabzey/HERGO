package com.hergo.backend.controller;

import com.hergo.backend.dto.request.UpdatePasswordRequest;
import com.hergo.backend.dto.request.UpdateProfileRequest;
import com.hergo.backend.entity.User;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Utilisateur connecté")
public class UserController {

    private final CurrentUserService currentUser;
    private final UserService userService;
    private final ReservationService reservationService;
    private final ReviewService reviewService;
    private final NotificationService notificationService;
    private final DtoMapper mapper;

    @GetMapping("/profile")
    @Operation(summary = "Consulter son profil")
    public Map<String, Object> profile() {
        return Map.of("user", mapper.toUser(currentUser.get()));
    }

    @PutMapping("/profile")
    @Operation(summary = "Modifier son profil")
    public Map<String, Object> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return Map.of("message", "Profil mis à jour", "user", userService.updateProfile(currentUser.get(), request));
    }

    @PutMapping("/password")
    @Operation(summary = "Changer son mot de passe")
    public Map<String, String> updatePassword(@Valid @RequestBody UpdatePasswordRequest request) {
        userService.updatePassword(currentUser.get(), request);
        return Map.of("message", "Mot de passe mis à jour");
    }

    @PostMapping(value = "/profile/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Envoyer une photo de profil (JPEG, PNG, WebP, 5 Mo max)")
    public Map<String, String> uploadAvatar(@RequestParam("avatar") MultipartFile file) {
        return Map.of("message", "Avatar mis à jour", "avatarUrl", userService.uploadAvatar(currentUser.get(), file));
    }

    @GetMapping("/reservations")
    @Operation(summary = "Mes réservations en tant que voyageur")
    public Map<String, Object> reservations() {
        return Map.of("reservations", reservationService.getForVoyageur(currentUser.get().getId()));
    }

    @GetMapping("/reviews")
    @Operation(summary = "Mes avis")
    public Map<String, Object> reviews() {
        return Map.of("reviews", reviewService.getByVoyageur(currentUser.get().getId()));
    }

    @GetMapping("/notifications")
    @Operation(summary = "Mes notifications")
    public Map<String, Object> notifications() {
        User user = currentUser.get();
        return Map.of("notifications", notificationService.getAllForUser(user.getId()));
    }
}
