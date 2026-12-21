package com.hergo.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "reviews")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_voyageur", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private User voyageur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_logement", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Logement logement;

    @Column(nullable = false)
    @Builder.Default
    private Integer note = 5;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String commentaire;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
