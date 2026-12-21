package com.hergo.backend.repository;

import com.hergo.backend.entity.Favori;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriRepository extends JpaRepository<Favori, Long> {
    List<Favori> findByVoyageurId(Long voyageurId);
    Optional<Favori> findByVoyageurIdAndLogementId(Long voyageurId, Long logementId);
    boolean existsByVoyageurIdAndLogementId(Long voyageurId, Long logementId);
    void deleteByVoyageurIdAndLogementId(Long voyageurId, Long logementId);
}
