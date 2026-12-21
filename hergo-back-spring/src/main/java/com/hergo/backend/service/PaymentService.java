package com.hergo.backend.service;

import com.hergo.backend.dto.request.MobileMoneyRequest;
import com.hergo.backend.dto.response.PaymentResponse;
import com.hergo.backend.entity.*;
import com.hergo.backend.entity.enums.*;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ForbiddenException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Paiement SIMULÉ : aucune passerelle réelle (Stripe, Wave, Orange Money) n'est appelée.
 * Le service enregistre le moyen, le montant, la référence et le statut du paiement.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final double ACOMPTE_RATIO = 0.3;

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationService notificationService;
    private final DtoMapper mapper;

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll().stream().map(mapper::toPayment).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getForUser(User user) {
        if (user.getRole() == Role.ADMIN) return getAllPayments();
        return paymentRepository.findByReservationVoyageurId(user.getId()).stream().map(mapper::toPayment).toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getById(Long id, User user) {
        Payment p = paymentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Paiement non trouvé."));
        if (user.getRole() != Role.ADMIN && !p.getReservation().getVoyageur().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Paiement non trouvé.");
        }
        return mapper.toPayment(p);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> createPaymentIntent(Long reservationId, String paymentType, User user) {
        Reservation reservation = findOwnReservation(reservationId, user);
        double montant = expectedAmount(reservation, paymentType);
        return Map.of(
            "reservationId", reservationId,
            "montant", montant,
            "currency", "XOF",
            "paymentType", paymentType == null ? "total" : paymentType,
            "clientSecret", "pi_simulated_" + UUID.randomUUID(),
            "simulated", true
        );
    }

    @Transactional
    public Map<String, Object> simulateMobileMoney(MobileMoneyRequest request, User user) {
        Reservation reservation = findOwnReservation(request.reservationId(), user);
        if (reservation.getStatut() == ReservationStatus.ANNULE || reservation.getStatut() == ReservationStatus.TERMINE) {
            throw new BusinessException("Cette réservation ne peut plus être payée.");
        }

        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(request.method().trim().toUpperCase().replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Méthode de paiement invalide. Utilisez WAVE ou ORANGE_MONEY.");
        }
        if (method == PaymentMethod.STRIPE) {
            throw new BusinessException("Utilisez WAVE ou ORANGE_MONEY pour un paiement mobile.");
        }

        // Le montant doit correspondre à l'acompte (30 %) ou au total : il n'est pas laissé au choix du client
        double total = reservation.getPrixTotal();
        double acompte = Math.round(total * ACOMPTE_RATIO);
        double amount = request.amount();
        if (Math.abs(amount - total) > 0.5 && Math.abs(amount - acompte) > 0.5) {
            throw new BusinessException("Montant invalide : attendu " + acompte + " (acompte) ou " + total + " XOF (total).");
        }
        // Les créneaux peuvent avoir été pris entre la création et le paiement
        if (reservationRepository.existsOverlappingReservationExcluding(reservation.getLogement().getId(),
                reservation.getDateDebut(), reservation.getDateFin(), reservation.getId())) {
            throw new BusinessException("Ces dates viennent d'être réservées par un autre voyageur.");
        }

        String ref = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        paymentRepository.save(Payment.builder()
            .reservation(reservation)
            .paymentMethod(method)
            .amount(amount)
            .currency("XOF")
            .status(PaymentStatus.SUCCESS)
            .phoneNumber(request.phoneNumber())
            .transactionReference(ref)
            .build());

        reservation.setStatut(ReservationStatus.CONFIRME);
        reservationRepository.save(reservation);

        notificationService.createPaymentNotification(reservation.getVoyageur(),
            "Paiement de " + amount + " XOF via " + method.name() + " confirmé. Référence : " + ref);
        notificationService.createReservationNotification(reservation.getLogement().getProprietaire(),
            "Paiement reçu pour « " + reservation.getLogement().getTitre() + " ». Réservation confirmée.");

        return Map.of(
            "success", true,
            "reference", ref,
            "method", method.name(),
            "amount", amount,
            "currency", "XOF",
            "simulated", true,
            "message", "Paiement simulé avec succès"
        );
    }

    private double expectedAmount(Reservation reservation, String paymentType) {
        return "acompte".equalsIgnoreCase(paymentType)
            ? Math.round(reservation.getPrixTotal() * ACOMPTE_RATIO)
            : reservation.getPrixTotal();
    }

    private Reservation findOwnReservation(Long reservationId, User user) {
        Reservation reservation = reservationRepository.findById(reservationId)
            .orElseThrow(() -> new ResourceNotFoundException("Réservation non trouvée."));
        if (!reservation.getVoyageur().getId().equals(user.getId())) {
            throw new ForbiddenException("Vous ne pouvez payer que vos propres réservations.");
        }
        return reservation;
    }
}
