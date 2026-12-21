package com.hergo.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_settings")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class UserSettings {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_user", nullable = false, unique = true)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private User user;

    @Builder.Default private boolean emailNotifications = true;
    @Builder.Default private boolean reservationNotifications = true;
    @Builder.Default private boolean departureReminders = true;
    @Builder.Default private boolean monthlyNewsletter = false;
    @Builder.Default private String language = "fr";
    @Builder.Default private String currency = "FCFA";
    @Builder.Default private String theme = "auto";
}
