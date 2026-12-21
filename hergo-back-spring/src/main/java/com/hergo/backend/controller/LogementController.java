package com.hergo.backend.controller;

import com.hergo.backend.dto.request.*;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.LogementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/logements")
@RequiredArgsConstructor
@Tag(name = "Logements")
public class LogementController {

    private final LogementService logementService;
    private final CurrentUserService currentUser;

    @GetMapping
    @Operation(summary = "Rechercher les logements publiés (filtres optionnels)")
    @SecurityRequirements
    public Map<String, Object> search(@RequestParam(required = false) String ville,
                                      @RequestParam(required = false) Double prixMin,
                                      @RequestParam(required = false) Double prixMax,
                                      @RequestParam(required = false) Integer capacite,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return Map.of("logements", logementService.search(ville, prixMin, prixMax, capacite, dateDebut, dateFin));
    }

    @GetMapping("/me")
    @Operation(summary = "Mes logements (hôte)")
    public Map<String, Object> mine() {
        return Map.of("logements", logementService.getMine(currentUser.get()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un logement (non publié : propriétaire ou admin seulement)")
    @SecurityRequirements
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("logement", logementService.getById(id, currentUser.find()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une annonce (soumise à validation)")
    public Map<String, Object> create(@Valid @RequestBody LogementRequest request) {
        return Map.of("message", "Logement créé", "logement", logementService.create(request, currentUser.get()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une annonce (repasse en validation si elle était publiée)")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody LogementRequest request) {
        return Map.of("message", "Logement mis à jour", "logement", logementService.update(id, request, currentUser.get()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une annonce")
    public Map<String, String> delete(@PathVariable Long id) {
        logementService.delete(id, currentUser.get());
        return Map.of("message", "Logement supprimé");
    }

    @PostMapping(value = "/{id}/images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une photo à l'annonce")
    public Map<String, Object> uploadImage(@PathVariable Long id, @RequestParam("image") MultipartFile file) {
        return Map.of("message", "Image ajoutée", "logement", logementService.uploadImage(id, file, currentUser.get()));
    }

    @PutMapping("/{id}/images")
    @Operation(summary = "Remplacer la liste des images (URL)")
    public Map<String, Object> images(@PathVariable Long id, @RequestBody ImagesRequest request) {
        return Map.of("message", "Images mises à jour", "logement", logementService.replaceImages(id, request.images(), currentUser.get()));
    }

    @PutMapping("/{id}/equipements")
    @Operation(summary = "Remplacer la liste des équipements")
    public Map<String, Object> equipements(@PathVariable Long id, @RequestBody EquipementsRequest request) {
        return Map.of("message", "Équipements mis à jour", "logement", logementService.replaceEquipements(id, request.equipements(), currentUser.get()));
    }

    @PutMapping("/{id}/espaces")
    @Operation(summary = "Remplacer la liste des espaces")
    public Map<String, Object> espaces(@PathVariable Long id, @RequestBody EspacesRequest request) {
        return Map.of("message", "Espaces mis à jour", "logement", logementService.replaceEspaces(id, request.espaces(), currentUser.get()));
    }
}
