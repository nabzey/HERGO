package com.hergo.backend.controller;

import com.hergo.backend.dto.request.ReviewRequest;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@Tag(name = "Avis")
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserService currentUser;

    @GetMapping("/logement/{logementId}")
    @Operation(summary = "Avis d'un logement")
    @SecurityRequirements
    public Map<String, Object> byLogement(@PathVariable Long logementId) {
        return Map.of("reviews", reviewService.getByLogement(logementId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un avis")
    @SecurityRequirements
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("review", reviewService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Laisser un avis (après un séjour, une fois par logement)")
    public Map<String, Object> create(@Valid @RequestBody ReviewRequest request) {
        return Map.of("message", "Avis créé", "review", reviewService.create(request, currentUser.get()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier son avis")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return Map.of("message", "Avis mis à jour", "review", reviewService.update(id, request, currentUser.get()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer son avis")
    public Map<String, String> delete(@PathVariable Long id) {
        reviewService.delete(id, currentUser.get());
        return Map.of("message", "Avis supprimé");
    }
}
