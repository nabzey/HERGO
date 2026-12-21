package com.hergo.backend.service;

import com.hergo.backend.dto.request.ReservationRequest;
import com.hergo.backend.dto.response.ReservationResponse;
import com.hergo.backend.entity.*;
import com.hergo.backend.entity.enums.*;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ForbiddenException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.*;
import com.hergo.backend.util.EnumParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final LogementRepository logementRepository;
    private final NotificationService notificationService;
    private final DtoMapper mapper;

    @Transactional(readOnly = true)
    public List<ReservationResponse> getAllForUser(User user) {
        List<Reservation> list = switch (user.getRole()) {
            case ADMIN -> reservationRepository.findAll();
            case HOTE -> reservationRepository.findByLogementProprietaireId(user.getId());
            case VOYAGEUR -> reservationRepository.findByVoyageurId(user.getId());
        };
        return list.stream().map(mapper::toReservation).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getForVoyageur(Long voyageurId) {
        return reservationRepository.findByVoyageurId(voyageurId).stream().map(mapper::toReservation).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getAll() {
        return reservationRepository.findAll().stream().map(mapper::toReservation).toList();
    }

    @Transactional(readOnly = true)
    public ReservationResponse getById(Long id, User user) {
        return mapper.toReservation(findAccessible(id, user));
    }

    @Transactional
    public ReservationResponse create(User voyageur, ReservationRequest request) {
        Long logementId = request.resolvedLogementId();
        LocalDate dateDebut = request.resolvedDateDebut();
        LocalDate dateFin = request.resolvedDateFin();
        if (logementId == null) throw new BusinessException("Logement requis.");
        if (dateDebut == null || dateFin == null) throw new BusinessException("Dates d'arrivée et de départ requises.");

        if (!dateDebut.isBefore(dateFin)) {
            throw new BusinessException("La date de départ doit être postérieure à la date d'arrivée.");
        }
        if (dateDebut.isBefore(LocalDate.now())) {
            throw new BusinessException("La date d'arrivée ne peut pas être dans le passé.");
        }

        Logement logement = logementRepository.findById(logementId)
            .orElseThrow(() -> new ResourceNotFoundException("Logement non trouvé."));

        if (logement.getStatut() != LogementStatus.PUBLIE) {
            throw new BusinessException("Ce logement n'est pas disponible à la réservation.");
        }
        if (logement.getProprietaire().getId().equals(voyageur.getId())) {
            throw new BusinessException("Vous ne pouvez pas réserver votre propre logement.");
        }
        if (request.getNombrePersonnes() > logement.getCapacite()) {
            throw new BusinessException("Le nombre de personnes dépasse la capacité du logement.");
        }

        // Règle critique : pas de chevauchement avec une réservation confirmée
        if (reservationRepository.existsOverlappingReservation(logementId, dateDebut, dateFin)) {
            throw new BusinessException("Ce logement n'est pas disponible pour les dates sélectionnées.");
        }

        long nbJours = ChronoUnit.DAYS.between(dateDebut, dateFin);
        Reservation reservation = Reservation.builder()
            .voyageur(voyageur)
            .logement(logement)
            .dateDebut(dateDebut)
            .dateFin(dateFin)
            .nombrePersonnes(request.getNombrePersonnes())
            .prixTotal(nbJours * logement.getPrixJour())
            .build();
        reservationRepository.save(reservation);

        notificationService.createReservationNotification(voyageur,
            "Votre réservation pour « " + logement.getTitre() + " » a bien été créée. En attente de confirmation.");
        notificationService.createReservationNotification(logement.getProprietaire(),
            "Nouvelle réservation reçue pour votre logement « " + logement.getTitre() + " ».");

        return mapper.toReservation(reservation);
    }

    /**
     * Seuls l'hôte du logement et l'administrateur changent le statut.
     * Le voyageur passe par l'annulation.
     */
    @Transactional
    public ReservationResponse updateStatut(Long id, String statut, User user) {
        Reservation r = findAccessible(id, user);
        boolean isHost = r.getLogement().getProprietaire().getId().equals(user.getId());
        if (user.getRole() != Role.ADMIN && !isHost) {
            throw new ForbiddenException("Seul l'hôte ou un administrateur peut modifier le statut.");
        }
        ReservationStatus newStatut = EnumParser.reservationStatus(statut);

        if (newStatut == ReservationStatus.CONFIRME && reservationRepository.existsOverlappingReservationExcluding(
                r.getLogement().getId(), r.getDateDebut(), r.getDateFin(), r.getId())) {
            throw new BusinessException("Une autre réservation confirmée occupe déjà ces dates.");
        }
        r.setStatut(newStatut);
        notificationService.createReservationNotification(r.getVoyageur(),
            "Le statut de votre réservation pour « " + r.getLogement().getTitre() + " » est passé à " + newStatut.name() + ".");
        return mapper.toReservation(reservationRepository.save(r));
    }

    @Transactional
    public ReservationResponse cancel(Long id, User user) {
        Reservation r = findAccessible(id, user);
        if (r.getStatut() == ReservationStatus.TERMINE || r.getStatut() == ReservationStatus.ANNULE) {
            throw new BusinessException("Cette réservation ne peut plus être annulée.");
        }
        r.setStatut(ReservationStatus.ANNULE);
        notificationService.createReservationNotification(r.getVoyageur(),
            "Votre réservation pour « " + r.getLogement().getTitre() + " » a été annulée.");
        notificationService.createReservationNotification(r.getLogement().getProprietaire(),
            "La réservation pour « " + r.getLogement().getTitre() + " » a été annulée.");
        return mapper.toReservation(reservationRepository.save(r));
    }

    @Transactional
    public void delete(Long id) {
        Reservation r = reservationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Réservation non trouvée."));
        reservationRepository.delete(r);
    }

    /** Accès : administrateur, voyageur auteur, ou hôte du logement. */
    Reservation findAccessible(Long id, User user) {
        Reservation r = reservationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Réservation non trouvée."));
        if (user.getRole() == Role.ADMIN) return r;
        if (r.getVoyageur().getId().equals(user.getId())) return r;
        if (r.getLogement().getProprietaire().getId().equals(user.getId())) return r;
        throw new ForbiddenException("Accès refusé à cette réservation.");
    }
}
