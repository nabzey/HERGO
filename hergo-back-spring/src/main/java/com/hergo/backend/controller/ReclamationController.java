package com.hergo.backend.controller;

import com.hergo.backend.dto.request.ReclamationRequest;
import com.hergo.backend.dto.response.ReclamationResponse;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.ReclamationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reclamations")
@RequiredArgsConstructor
@Tag(name = "Réclamations")
public class ReclamationController {

    private final ReclamationService reclamationService;
    private final CurrentUserService currentUser;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Déposer une réclamation sur un logement réservé")
    public Map<String, Object> create(@Valid @RequestBody ReclamationRequest request) {
        return Map.of("message", "Réclamation créée", "reclamation", reclamationService.create(request, currentUser.get()));
    }

    /** Le front attend ici un tableau brut. */
    @GetMapping("/my")
    @Operation(summary = "Mes réclamations")
    public List<ReclamationResponse> mine() {
        return reclamationService.getMine(currentUser.get());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une réclamation")
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("reclamation", reclamationService.getById(id, currentUser.get()));
    }
}
