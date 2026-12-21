package com.hergo.backend.repository;

import com.hergo.backend.entity.Logement;
import com.hergo.backend.entity.enums.LogementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface LogementRepository extends JpaRepository<Logement, Long> {
    List<Logement> findByStatut(LogementStatus statut);
    List<Logement> findByProprietaireId(Long proprietaireId);

    @Query("SELECT l FROM Logement l WHERE l.statut = 'PUBLIE' " +
           "AND (:ville IS NULL OR LOWER(l.ville) LIKE LOWER(CONCAT('%', :ville, '%'))) " +
           "AND (:prixMin IS NULL OR l.prixJour >= :prixMin) " +
           "AND (:prixMax IS NULL OR l.prixJour <= :prixMax) " +
           "AND (:capacite IS NULL OR l.capacite >= :capacite)")
    List<Logement> search(@Param("ville") String ville,
                          @Param("prixMin") Double prixMin,
                          @Param("prixMax") Double prixMax,
                          @Param("capacite") Integer capacite);
}
