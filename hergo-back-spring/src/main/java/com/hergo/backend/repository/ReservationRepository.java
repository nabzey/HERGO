package com.hergo.backend.repository;

import com.hergo.backend.entity.Reservation;
import com.hergo.backend.entity.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByVoyageurId(Long voyageurId);
    List<Reservation> findByLogementId(Long logementId);
    List<Reservation> findByLogementProprietaireId(Long proprietaireId);

    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.logement.id = :logementId " +
           "AND r.statut = 'CONFIRME' " +
           "AND r.dateDebut < :dateFin AND r.dateFin > :dateDebut")
    boolean existsOverlappingReservation(@Param("logementId") Long logementId,
                                          @Param("dateDebut") LocalDate dateDebut,
                                          @Param("dateFin") LocalDate dateFin);

    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.logement.id = :logementId " +
           "AND r.statut = 'CONFIRME' AND r.id != :excludeId " +
           "AND r.dateDebut < :dateFin AND r.dateFin > :dateDebut")
    boolean existsOverlappingReservationExcluding(@Param("logementId") Long logementId,
                                                   @Param("dateDebut") LocalDate dateDebut,
                                                   @Param("dateFin") LocalDate dateFin,
                                                   @Param("excludeId") Long excludeId);

    List<Reservation> findByStatut(ReservationStatus statut);
}
