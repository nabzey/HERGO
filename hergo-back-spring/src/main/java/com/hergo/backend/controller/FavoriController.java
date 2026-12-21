package com.hergo.backend.controller;

import com.hergo.backend.dto.request.FavoriRequest;
import com.hergo.backend.dto.response.FavoriResponse;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.FavoriService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/favoris")
@RequiredArgsConstructor
@Tag(name = "Favoris")
public class FavoriController {

    private final FavoriService favoriService;
    private final CurrentUserService currentUser;

    @GetMapping
    @Operation(summary = "Mes favoris")
    public List<FavoriResponse> getAll() {
        return favoriService.getAll(currentUser.get());
    }

    @PostMapping
    @Operation(summary = "Ajouter un favori")
    public Map<String, Object> add(@Valid @RequestBody FavoriRequest request) {
        return favoriService.add(request.idLogement(), currentUser.get());
    }

    @DeleteMapping("/{idLogement}")
    @Operation(summary = "Retirer un favori")
    public Map<String, Object> remove(@PathVariable Long idLogement) {
        return favoriService.remove(idLogement, currentUser.get());
    }

    @GetMapping("/check/{idLogement}")
    @Operation(summary = "Savoir si un logement est en favori")
    public Map<String, Boolean> check(@PathVariable Long idLogement) {
        return Map.of("isFavori", favoriService.isFavori(idLogement, currentUser.get()));
    }
}
