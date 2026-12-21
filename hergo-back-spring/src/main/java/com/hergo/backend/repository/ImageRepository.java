package com.hergo.backend.repository;

import com.hergo.backend.entity.Image;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ImageRepository extends JpaRepository<Image, Long> {
    List<Image> findByLogementId(Long logementId);
    void deleteByLogementId(Long logementId);
}
