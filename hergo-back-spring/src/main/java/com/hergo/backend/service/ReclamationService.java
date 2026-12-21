package com.hergo.backend.service;

import com.hergo.backend.dto.request.ReclamationRequest;
import com.hergo.backend.dto.response.ReclamationResponse;
import com.hergo.backend.entity.*;
import com.hergo.backend.entity.enums.ReservationStatus;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.*;
import com.hergo.backend.util.EnumParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final LogementRepository logementRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final DtoMapper mapper;

    @Transactional
    public ReclamationResponse create(ReclamationRequest req, User voyageur) {
        Long logementId = req.resolvedLogementId();
        if (logementId == null) throw new BusinessException("Logement requis.");
        Logement logement = logementRepository.findById(logementId)
            .orElseThrow(() -> new ResourceNotFoundException("Logement non trouvé."));

        boolean aReserve = reservationRepository.findByVoyageurId(voyageur.getId()).stream()
            .anyMatch(r -> r.getLogement().getId().equals(logementId) && r.getStatut() != ReservationStatus.ANNULE);
        if (!aReserve) {
            throw new BusinessException("Vous ne pouvez faire une réclamation que sur un logement réservé.");
        }
        Reclamation rec = reclamationRepository.save(Reclamation.builder()
            .voyageur(voyageur)
            .logement(logement)
            .sujet(req.getSujet().trim())
            .description(req.getDescription().trim())
            .build());
        userRepository.findByRole(Role.ADMIN).forEach(admin -> notificationService.createSystemNotification(admin,
            "Nouvelle réclamation : « " + rec.getSujet() + " »."));
        return mapper.toReclamation(rec);
    }

    @Transactional(readOnly = true)
    public List<ReclamationResponse> getMine(User user) {
        return reclamationRepository.findByVoyageurId(user.getId()).stream().map(mapper::toReclamation).toList();
    }

    @Transactional(readOnly = true)
    public ReclamationResponse getById(Long id, User user) {
        Reclamation rec = find(id);
        if (user.getRole() != Role.ADMIN && !rec.getVoyageur().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Réclamation non trouvée.");
        }
        return mapper.toReclamation(rec);
    }

    @Transactional(readOnly = true)
    public List<ReclamationResponse> getAll() {
        return reclamationRepository.findAll().stream().map(mapper::toReclamation).toList();
    }

    @Transactional
    public ReclamationResponse updateStatus(Long id, String statut) {
        Reclamation rec = find(id);
        rec.setStatut(EnumParser.reclamationStatus(statut));
        notificationService.createSystemNotification(rec.getVoyageur(),
            "Votre réclamation « " + rec.getSujet() + " » est passée au statut " + rec.getStatut().name() + ".");
        return mapper.toReclamation(reclamationRepository.save(rec));
    }

    @Transactional
    public void delete(Long id) {
        reclamationRepository.delete(find(id));
    }

    private Reclamation find(Long id) {
        return reclamationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Réclamation non trouvée."));
    }
}
