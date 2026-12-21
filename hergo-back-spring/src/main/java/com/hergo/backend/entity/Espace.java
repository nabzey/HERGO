package com.hergo.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "espaces")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Espace {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_logement", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Logement logement;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
