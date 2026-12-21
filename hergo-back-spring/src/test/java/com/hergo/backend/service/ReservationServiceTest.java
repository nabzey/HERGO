package com.hergo.backend.service;

import com.hergo.backend.dto.request.ReservationRequest;
import com.hergo.backend.dto.response.ReservationResponse;
import com.hergo.backend.entity.Logement;
import com.hergo.backend.entity.Reservation;
import com.hergo.backend.entity.User;
import com.hergo.backend.entity.enums.LogementStatus;
import com.hergo.backend.entity.enums.ReservationStatus;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ForbiddenException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.LogementRepository;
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
import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires des règles métier de réservation (EF-06, EF-07). */
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock ReservationRepository reservationRepository;
    @Mock LogementRepository logementRepository;
    @Mock NotificationService notificationService;
    @Spy DtoMapper mapper = new DtoMapper();
    @InjectMocks ReservationService service;

    User hote;
    User voyageur;
    Logement logement;

    @BeforeEach
    void setUp() {
        hote = User.builder().id(1L).firstName("Awa").lastName("Diop").email("hote@test.sn").role(Role.HOTE).build();
        voyageur = User.builder().id(2L).firstName("Moussa").lastName("Fall").email("voy@test.sn").role(Role.VOYAGEUR).build();
        logement = Logement.builder().id(10L).titre("Studio Almadies").description("d").prixJour(25000.0)
            .capacite(2).adresse("a").ville("Dakar").pays("Sénégal").statut(LogementStatus.PUBLIE)
            .proprietaire(hote).images(new ArrayList<>()).build();
    }

    private ReservationRequest request(LocalDate debut, LocalDate fin, int personnes) {
        ReservationRequest r = new ReservationRequest();
        r.setIdLogement(10L);
        r.setDateDebut(debut);
        r.setDateFin(fin);
        r.setNombrePersonnes(personnes);
        return r;
    }

    @Test
    @DisplayName("T-05 : une réservation valide est enregistrée avec le bon prix total")
    void createsReservationWithTotalPrice() {
        when(logementRepository.findById(10L)).thenReturn(Optional.of(logement));
        when(reservationRepository.existsOverlappingReservation(any(), any(), any())).thenReturn(false);
        LocalDate debut = LocalDate.now().plusDays(5);

        ReservationResponse res = service.create(voyageur, request(debut, debut.plusDays(3), 2));

        assertThat(res.prixTotal()).isEqualTo(75000.0);
        assertThat(res.statut()).isEqualTo("EN_ATTENTE");
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    @DisplayName("T-06 : une réservation qui chevauche une réservation confirmée est refusée")
    void rejectsOverlap() {
        when(logementRepository.findById(10L)).thenReturn(Optional.of(logement));
        when(reservationRepository.existsOverlappingReservation(any(), any(), any())).thenReturn(true);
        LocalDate debut = LocalDate.now().plusDays(5);

        assertThatThrownBy(() -> service.create(voyageur, request(debut, debut.plusDays(2), 1)))
            .isInstanceOf(BusinessException.class).hasMessageContaining("pas disponible");
        verify(reservationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Une date de départ antérieure ou égale à l'arrivée est refusée")
    void rejectsInvertedDates() {
        LocalDate debut = LocalDate.now().plusDays(5);
        assertThatThrownBy(() -> service.create(voyageur, request(debut, debut, 1)))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Une date d'arrivée dans le passé est refusée")
    void rejectsPastDates() {
        assertThatThrownBy(() -> service.create(voyageur, request(LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), 1)))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Un logement non publié ne peut pas être réservé")
    void rejectsUnpublishedLogement() {
        logement.setStatut(LogementStatus.EN_ATTENTE);
        when(logementRepository.findById(10L)).thenReturn(Optional.of(logement));
        LocalDate debut = LocalDate.now().plusDays(5);
        assertThatThrownBy(() -> service.create(voyageur, request(debut, debut.plusDays(1), 1)))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Le nombre de personnes ne peut pas dépasser la capacité")
    void rejectsOverCapacity() {
        when(logementRepository.findById(10L)).thenReturn(Optional.of(logement));
        LocalDate debut = LocalDate.now().plusDays(5);
        assertThatThrownBy(() -> service.create(voyageur, request(debut, debut.plusDays(1), 3)))
            .isInstanceOf(BusinessException.class).hasMessageContaining("capacité");
    }

    @Test
    @DisplayName("Un hôte ne peut pas réserver son propre logement")
    void rejectsOwnLogement() {
        when(logementRepository.findById(10L)).thenReturn(Optional.of(logement));
        LocalDate debut = LocalDate.now().plusDays(5);
        assertThatThrownBy(() -> service.create(hote, request(debut, debut.plusDays(1), 1)))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("T-09 : un voyageur ne peut pas confirmer lui-même sa réservation")
    void voyageurCannotChangeStatus() {
        Reservation r = Reservation.builder().id(5L).voyageur(voyageur).logement(logement)
            .dateDebut(LocalDate.now().plusDays(5)).dateFin(LocalDate.now().plusDays(6))
            .nombrePersonnes(1).prixTotal(25000.0).statut(ReservationStatus.EN_ATTENTE).build();
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.updateStatut(5L, "CONFIRME", voyageur))
            .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("L'hôte ne peut pas confirmer une réservation si les dates sont déjà prises")
    void hostCannotConfirmOverlapping() {
        Reservation r = Reservation.builder().id(5L).voyageur(voyageur).logement(logement)
            .dateDebut(LocalDate.now().plusDays(5)).dateFin(LocalDate.now().plusDays(6))
            .nombrePersonnes(1).prixTotal(25000.0).statut(ReservationStatus.EN_ATTENTE).build();
        when(reservationRepository.findById(5L)).thenReturn(Optional.of(r));
        when(reservationRepository.existsOverlappingReservationExcluding(any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.updateStatut(5L, "CONFIRME", hote))
            .isInstanceOf(BusinessException.class);
    }
}
