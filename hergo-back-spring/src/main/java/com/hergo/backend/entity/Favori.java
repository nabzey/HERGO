package com.hergo.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "favoris", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"id_voyageur", "id_logement"})
})
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Favori {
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

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
