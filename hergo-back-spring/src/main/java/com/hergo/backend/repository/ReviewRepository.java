package com.hergo.backend.repository;

import com.hergo.backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByLogementId(Long logementId);
    List<Review> findByVoyageurId(Long voyageurId);
    boolean existsByVoyageurIdAndLogementId(Long voyageurId, Long logementId);

    @Query("SELECT AVG(r.note) FROM Review r WHERE r.logement.id = :logementId")
    Double getAverageNoteByLogementId(@Param("logementId") Long logementId);
}
