package com.hergo.backend.repository;

import com.hergo.backend.entity.Reclamation;
import com.hergo.backend.entity.enums.ReclamationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {
    List<Reclamation> findByVoyageurId(Long voyageurId);
    List<Reclamation> findByStatut(ReclamationStatus statut);
}
