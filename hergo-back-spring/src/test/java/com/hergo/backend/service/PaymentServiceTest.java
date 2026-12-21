package com.hergo.backend.service;

import com.hergo.backend.dto.request.MobileMoneyRequest;
import com.hergo.backend.entity.Logement;
import com.hergo.backend.entity.Payment;
import com.hergo.backend.entity.Reservation;
import com.hergo.backend.entity.User;
import com.hergo.backend.entity.enums.ReservationStatus;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ForbiddenException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.PaymentRepository;
import com.hergo.backend.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires du paiement simulé (EF-08). */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock PaymentRepository paymentRepository;
    @Mock ReservationRepository reservationRepository;
    @Mock NotificationService notificationService;
    @Spy DtoMapper mapper = new DtoMapper();
    @InjectMocks PaymentService service;

    User voyageur;
    Reservation reservation;

    @BeforeEach
    void setUp() {
        User hote = User.builder().id(1L).firstName("Awa").lastName("Diop").role(Role.HOTE).build();
        voyageur = User.builder().id(2L).firstName("Moussa").lastName("Fall").role(Role.VOYAGEUR).build();
        Logement logement = Logement.builder().id(10L).titre("Studio").prixJour(25000.0).proprietaire(hote).build();
        reservation = Reservation.builder().id(5L).voyageur(voyageur).logement(logement)
            .dateDebut(LocalDate.now().plusDays(5)).dateFin(LocalDate.now().plusDays(7))
            .nombrePersonnes(1).prixTotal(50000.0).statut(ReservationStatus.EN_ATTENTE).build();
    }

    @Test
    @DisplayName("T-07 : un paiement Wave du montant total confirme la réservation et conserve son statut")
    void validPaymentConfirmsReservation() {
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(reservation));

        Map<String, Object> result = service.simulateMobileMoney(
            new MobileMoneyRequest(5L, 50000.0, "WAVE", "+221770000000"), voyageur);

        assertThat(result).containsEntry("success", true).containsEntry("simulated", true);
        assertThat(reservation.getStatut()).isEqualTo(ReservationStatus.CONFIRME);
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    @DisplayName("L'acompte de 30 % est accepté")
    void depositAccepted() {
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(reservation));
        service.simulateMobileMoney(new MobileMoneyRequest(5L, 15000.0, "ORANGE_MONEY", "+221770000000"), voyageur);
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    @DisplayName("Un montant arbitraire est refusé")
    void wrongAmountRejected() {
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(reservation));
        assertThatThrownBy(() -> service.simulateMobileMoney(
            new MobileMoneyRequest(5L, 100.0, "WAVE", "+221770000000"), voyageur))
            .isInstanceOf(BusinessException.class);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Un utilisateur ne peut pas payer la réservation d'un autre")
    void cannotPayOthersReservation() {
        User autre = User.builder().id(99L).role(Role.VOYAGEUR).build();
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(reservation));
        assertThatThrownBy(() -> service.simulateMobileMoney(
            new MobileMoneyRequest(5L, 50000.0, "WAVE", "+221770000000"), autre))
            .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Une réservation annulée ne peut plus être payée")
    void cancelledReservationRejected() {
        reservation.setStatut(ReservationStatus.ANNULE);
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(reservation));
        assertThatThrownBy(() -> service.simulateMobileMoney(
            new MobileMoneyRequest(5L, 50000.0, "WAVE", "+221770000000"), voyageur))
            .isInstanceOf(BusinessException.class);
    }
}
