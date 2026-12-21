package com.hergo.backend.mapper;

import com.hergo.backend.dto.response.*;
import com.hergo.backend.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Conversion des entités JPA en DTO de réponse.
 * Les entités ne sont jamais renvoyées directement : cela évite d'exposer
 * les mots de passe, les OTP et les relations chargées paresseusement.
 */
@Component
public class DtoMapper {

    public UserResponse toUser(User u) {
        return new UserResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(),
            u.getRole().name(), u.getStatus().name(), u.getPhone(), u.getAvatar(),
            u.getVille(), u.getPays(), u.getBio(), u.getCreatedAt(), u.getUpdatedAt());
    }

    public UserSummary toSummary(User u) {
        if (u == null) return null;
        return new UserSummary(u.getId(), u.getFirstName(), u.getLastName(), u.getAvatar());
    }

    public List<ImageResponse> toImages(Logement l) {
        if (l.getImages() == null) return List.of();
        return l.getImages().stream().map(i -> new ImageResponse(i.getId(), i.getUrl(), l.getId())).toList();
    }

    public LogementResponse toLogement(Logement l) {
        List<Review> reviews = l.getReviews() == null ? List.of() : l.getReviews();
        Double rating = reviews.isEmpty() ? null
            : Math.round(reviews.stream().mapToInt(Review::getNote).average().orElse(0) * 10) / 10.0;
        return new LogementResponse(l.getId(), l.getTitre(), l.getDescription(), l.getPrixJour(),
            l.getCapacite(), l.getAdresse(), l.getVille(), l.getPays(), l.getLongitude(), l.getLatitude(),
            l.getStatut().name(), l.getProprietaire().getId(), toSummary(l.getProprietaire()),
            toImages(l),
            l.getEquipements() == null ? List.of()
                : l.getEquipements().stream().map(e -> new EquipementResponse(e.getId(), e.getNom())).toList(),
            l.getEspaces() == null ? List.of()
                : l.getEspaces().stream().map(e -> new EspaceResponse(e.getId(), e.getNom(), e.getDescription())).toList(),
            rating, reviews.size(), l.getCreatedAt(), l.getUpdatedAt());
    }

    public LogementSummary toLogementSummary(Logement l) {
        return new LogementSummary(l.getId(), l.getTitre(), l.getVille(), l.getPays(), l.getPrixJour(),
            l.getProprietaire().getId(), toImages(l));
    }

    public ReservationResponse toReservation(Reservation r) {
        Logement l = r.getLogement();
        User v = r.getVoyageur();
        return new ReservationResponse(r.getId(), l.getId(), v.getId(), r.getDateDebut(), r.getDateFin(),
            r.getNombrePersonnes(), r.getPrixTotal(), r.getStatut().name(),
            l.getTitre(), l.getVille(), v.getFirstName(), v.getLastName(),
            toLogementSummary(l), toSummary(v), r.getCreatedAt(), r.getUpdatedAt());
    }

    public ReviewResponse toReview(Review r) {
        return new ReviewResponse(r.getId(), r.getLogement().getId(), r.getVoyageur().getId(), r.getNote(),
            r.getCommentaire(), toSummary(r.getVoyageur()), r.getCreatedAt(), r.getUpdatedAt());
    }

    public NotificationResponse toNotification(Notification n) {
        boolean lu = Boolean.TRUE.equals(n.getLu());
        return new NotificationResponse(n.getId(), n.getMessage(), n.getType().name(), lu, lu, n.getCreatedAt());
    }

    public ReclamationResponse toReclamation(Reclamation r) {
        Logement l = r.getLogement();
        String statut = r.getStatut().name();
        return new ReclamationResponse(r.getId(), l.getId(), r.getVoyageur().getId(), r.getSujet(),
            r.getDescription(), statut, statut, l.getTitre(), l.getVille(), l.getPays(),
            toSummary(r.getVoyageur()), r.getCreatedAt(), r.getUpdatedAt());
    }

    public FavoriResponse toFavori(Favori f) {
        Logement l = f.getLogement();
        return new FavoriResponse(f.getId(), l.getId(), l.getTitre(), l.getVille(), l.getPays(),
            l.getPrixJour(), toImages(l), f.getCreatedAt());
    }

    public PaymentResponse toPayment(Payment p) {
        return new PaymentResponse(p.getId(), p.getReservation().getId(), p.getPaymentMethod().name(),
            p.getAmount(), p.getCurrency(), p.getStatus().name(), p.getTransactionReference(), p.getCreatedAt());
    }

    public SettingsResponse toSettings(UserSettings s) {
        return new SettingsResponse(s.isEmailNotifications(), s.isReservationNotifications(),
            s.isDepartureReminders(), s.isMonthlyNewsletter(), s.getLanguage(), s.getCurrency(), s.getTheme());
    }
}
