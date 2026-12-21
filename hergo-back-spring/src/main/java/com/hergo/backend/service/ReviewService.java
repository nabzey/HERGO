package com.hergo.backend.service;

import com.hergo.backend.dto.request.ReviewRequest;
import com.hergo.backend.dto.response.ReviewResponse;
import com.hergo.backend.entity.*;
import com.hergo.backend.entity.enums.ReservationStatus;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ForbiddenException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final Set<ReservationStatus> SEJOUR_EFFECTUE = Set.of(ReservationStatus.CONFIRME, ReservationStatus.TERMINE);

    private final ReviewRepository reviewRepository;
    private final LogementRepository logementRepository;
    private final ReservationRepository reservationRepository;
    private final DtoMapper mapper;

    @Transactional(readOnly = true)
    public List<ReviewResponse> getByLogement(Long logementId) {
        return reviewRepository.findByLogementId(logementId).stream().map(mapper::toReview).toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getByVoyageur(Long voyageurId) {
        return reviewRepository.findByVoyageurId(voyageurId).stream().map(mapper::toReview).toList();
    }

    @Transactional(readOnly = true)
    public ReviewResponse getById(Long id) {
        return mapper.toReview(find(id));
    }

    /** Un avis n'est possible qu'après une réservation confirmée ou terminée, et une seule fois par logement. */
    @Transactional
    public ReviewResponse create(ReviewRequest req, User voyageur) {
        Long logementId = req.resolvedLogementId();
        if (logementId == null) throw new BusinessException("Logement requis.");
        if (req.getCommentaire() == null || req.getCommentaire().isBlank()) throw new BusinessException("Commentaire requis.");
        Logement logement = logementRepository.findById(logementId)
            .orElseThrow(() -> new ResourceNotFoundException("Logement non trouvé."));

        boolean aSejourne = reservationRepository.findByVoyageurId(voyageur.getId()).stream()
            .anyMatch(r -> r.getLogement().getId().equals(logementId) && SEJOUR_EFFECTUE.contains(r.getStatut()));
        if (!aSejourne) {
            throw new BusinessException("Vous devez avoir réservé ce logement pour laisser un avis.");
        }
        if (reviewRepository.existsByVoyageurIdAndLogementId(voyageur.getId(), logementId)) {
            throw new BusinessException("Vous avez déjà laissé un avis pour ce logement.");
        }
        Review review = Review.builder()
            .voyageur(voyageur)
            .logement(logement)
            .note(req.getNote() == null ? 5 : req.getNote())
            .commentaire(req.getCommentaire().trim())
            .build();
        return mapper.toReview(reviewRepository.save(review));
    }

    @Transactional
    public ReviewResponse update(Long id, ReviewRequest req, User user) {
        Review review = findOwned(id, user);
        if (req.getNote() != null) review.setNote(req.getNote());
        if (req.getCommentaire() != null) review.setCommentaire(req.getCommentaire().trim());
        return mapper.toReview(reviewRepository.save(review));
    }

    @Transactional
    public void delete(Long id, User user) {
        reviewRepository.delete(findOwned(id, user));
    }

    private Review find(Long id) {
        return reviewRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Avis non trouvé."));
    }

    private Review findOwned(Long id, User user) {
        Review review = find(id);
        if (user.getRole() != Role.ADMIN && !review.getVoyageur().getId().equals(user.getId())) {
            throw new ForbiddenException("Vous ne pouvez modifier que vos propres avis.");
        }
        return review;
    }
}
