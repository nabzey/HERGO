package com.hergo.backend.service;

import com.hergo.backend.dto.response.FavoriResponse;
import com.hergo.backend.entity.Favori;
import com.hergo.backend.entity.Logement;
import com.hergo.backend.entity.User;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.FavoriRepository;
import com.hergo.backend.repository.LogementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FavoriService {

    private final FavoriRepository favoriRepository;
    private final LogementRepository logementRepository;
    private final DtoMapper mapper;

    @Transactional(readOnly = true)
    public List<FavoriResponse> getAll(User user) {
        return favoriRepository.findByVoyageurId(user.getId()).stream().map(mapper::toFavori).toList();
    }

    /** Idempotent : ajouter deux fois le même favori ne crée pas de doublon. */
    @Transactional
    public Map<String, Object> add(Long logementId, User user) {
        if (favoriRepository.existsByVoyageurIdAndLogementId(user.getId(), logementId)) {
            return Map.of("message", "Déjà dans vos favoris", "isFavori", true);
        }
        Logement logement = logementRepository.findById(logementId)
            .orElseThrow(() -> new ResourceNotFoundException("Logement non trouvé."));
        Favori favori = favoriRepository.save(Favori.builder().voyageur(user).logement(logement).build());
        return Map.of("message", "Ajouté aux favoris", "isFavori", true, "favori", mapper.toFavori(favori));
    }

    @Transactional
    public Map<String, Object> remove(Long logementId, User user) {
        favoriRepository.deleteByVoyageurIdAndLogementId(user.getId(), logementId);
        return Map.of("message", "Retiré des favoris", "isFavori", false);
    }

    @Transactional(readOnly = true)
    public boolean isFavori(Long logementId, User user) {
        return favoriRepository.existsByVoyageurIdAndLogementId(user.getId(), logementId);
    }
}
