package com.hergo.backend.config;

import com.hergo.backend.entity.*;
import com.hergo.backend.entity.enums.*;
import com.hergo.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Jeu de données FICTIF pour la démonstration et les tests manuels.
 * <p>
 * Activé uniquement avec app.seed.enabled=true (variable APP_SEED_ENABLED), jamais en production.
 * Il ne s'exécute que si la base ne contient aucun utilisateur : il n'écrase donc jamais de données.
 * Les dates sont calculées à partir du jour du démarrage pour que la démo reste cohérente.
 * Les comptes créés sont décrits dans DEMO.md.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final LogementRepository logementRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final FavoriRepository favoriRepository;
    private final ReclamationRepository reclamationRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.password}")
    private String demoPassword;

    private final LocalDate today = LocalDate.now();

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Données de démo ignorées : la base contient déjà des utilisateurs.");
            return;
        }
        String hash = passwordEncoder.encode(demoPassword);

        // --- Utilisateurs ---
        User admin = user("Mariama", "Ba", "admin@hergo.sn", Role.ADMIN, "+221770000001", "Dakar", hash);
        User awa = user("Awa", "Diop", "awa.diop@hergo.sn", Role.HOTE, "+221771112233", "Dakar", hash);
        User ibrahima = user("Ibrahima", "Ndiaye", "ibrahima.ndiaye@hergo.sn", Role.HOTE, "+221772223344", "Saint-Louis", hash);
        User khady = user("Khady", "Sarr", "khady.sarr@hergo.sn", Role.HOTE, "+221773334455", "Mbour", hash);
        User moussa = user("Moussa", "Fall", "moussa.fall@hergo.sn", Role.VOYAGEUR, "+221774445566", "Thiès", hash);
        User fatou = user("Fatou", "Sow", "fatou.sow@hergo.sn", Role.VOYAGEUR, "+221775556677", "Dakar", hash);
        User cheikh = user("Cheikh", "Gueye", "cheikh.gueye@hergo.sn", Role.VOYAGEUR, "+221776667788", "Kaolack", hash);
        User aminata = user("Aminata", "Faye", "aminata.faye@hergo.sn", Role.VOYAGEUR, "+221777778899", "Ziguinchor", hash);
        User suspendu = user("Ousmane", "Diallo", "ousmane.diallo@hergo.sn", Role.VOYAGEUR, "+221778889900", "Dakar", hash);
        suspendu.setStatus(UserStatus.SUSPENDU);
        userRepository.saveAll(List.of(admin, awa, ibrahima, khady, moussa, fatou, cheikh, aminata, suspendu));

        // --- Logements ---
        Logement almadies = logement(awa, "Appartement vue mer aux Almadies",
            "Bel appartement lumineux de 3 pièces avec terrasse face à l'océan, à 5 minutes de la plage de Ngor.",
            45000, 4, "Route des Almadies", "Dakar", 14.7453, -17.5130, LogementStatus.PUBLIE,
            List.of("Wifi", "Climatisation", "Cuisine équipée", "Terrasse", "Parking"),
            List.<String[]>of(new String[]{"Salon", "Salon spacieux avec canapé convertible"},
                    new String[]{"Chambre principale", "Lit double et salle de bain privative"}),
            "almadies");
        Logement plateau = logement(awa, "Studio moderne au Plateau",
            "Studio meublé au cœur du centre-ville, idéal pour un séjour professionnel.",
            25000, 2, "Avenue Léopold Sédar Senghor", "Dakar", 14.6681, -17.4366, LogementStatus.PUBLIE,
            List.of("Wifi", "Climatisation", "Bureau", "Ascenseur"),
            List.<String[]>of(new String[]{"Pièce principale", "Lit double et coin bureau"}), "plateau");
        Logement ngor = logement(awa, "Chambre d'hôte sur l'île de Ngor",
            "Chambre calme dans une maison d'hôte, accès en pirogue, petit-déjeuner inclus.",
            20000, 2, "Île de Ngor", "Dakar", 14.7560, -17.5150, LogementStatus.PUBLIE,
            List.of("Petit-déjeuner", "Vue mer", "Ventilateur"), List.of(), "ngor");
        Logement saintLouis = logement(ibrahima, "Maison coloniale sur l'île de Saint-Louis",
            "Maison de caractère classée, à deux pas du pont Faidherbe, avec patio intérieur.",
            55000, 6, "Quai Henri Jay", "Saint-Louis", 16.0244, -16.5050, LogementStatus.PUBLIE,
            List.of("Wifi", "Patio", "Cuisine équipée", "Climatisation"),
            List.<String[]>of(new String[]{"Patio", "Cour intérieure ombragée"},
                    new String[]{"Chambres", "Trois chambres doubles"}), "saint-louis");
        Logement lompoul = logement(ibrahima, "Tente nomade au désert de Lompoul",
            "Nuit sous tente mauritanienne au milieu des dunes, dîner et animation inclus.",
            35000, 3, "Désert de Lompoul", "Lompoul", 15.4580, -16.6960, LogementStatus.PUBLIE,
            List.of("Repas inclus", "Activités", "Parking"), List.of(), "lompoul");
        Logement saly = logement(khady, "Villa avec piscine à Saly",
            "Grande villa familiale avec piscine privée et jardin, à 300 m de la plage.",
            90000, 8, "Saly Portudal", "Saly", 14.4460, -17.0110, LogementStatus.PUBLIE,
            List.of("Piscine", "Wifi", "Climatisation", "Jardin", "Barbecue", "Parking"),
            List.<String[]>of(new String[]{"Piscine", "Piscine privée 8 x 4 m"},
                    new String[]{"Jardin", "Jardin arboré avec salon extérieur"}), "saly");
        Logement somone = logement(khady, "Bungalow sur la lagune de la Somone",
            "Bungalow en bois au bord de la lagune, idéal pour observer les oiseaux.",
            40000, 2, "Lagune de la Somone", "Somone", 14.4890, -17.0830, LogementStatus.PUBLIE,
            List.of("Vue lagune", "Kayak", "Petit-déjeuner"), List.of(), "somone");
        Logement capSkirring = logement(khady, "Case à impluvium au Cap Skirring",
            "Case traditionnelle diola rénovée, à 10 minutes à pied de la plage.",
            30000, 4, "Route de la plage", "Cap Skirring", 12.3930, -16.7460, LogementStatus.EN_ATTENTE,
            List.of("Ventilateur", "Moustiquaires"), List.of(), "cap-skirring");
        Logement lacRose = logement(awa, "Lodge au bord du Lac Rose",
            "Lodge écologique avec vue sur le lac. Annonce en cours de rédaction.",
            38000, 4, "Lac Retba", "Niaga", 14.8390, -17.2340, LogementStatus.BROUILLON,
            List.of("Vue lac"), List.of(), "lac-rose");
        Logement thies = logement(ibrahima, "Chambre en centre-ville de Thiès",
            "Annonce refusée : photos et description insuffisantes.",
            15000, 1, "Avenue Lamine Guèye", "Thiès", 14.7910, -16.9260, LogementStatus.REJETE,
            List.of(), List.of(), "thies");
        logementRepository.saveAll(List.of(almadies, plateau, ngor, saintLouis, lompoul, saly, somone, capSkirring, lacRose, thies));

        // --- Réservations (passées, en cours, à venir, annulées) ---
        Reservation r1 = reservation(moussa, almadies, -40, 4, 2, ReservationStatus.TERMINE);
        Reservation r2 = reservation(fatou, saintLouis, -25, 3, 4, ReservationStatus.TERMINE);
        Reservation r3 = reservation(cheikh, saly, -15, 5, 6, ReservationStatus.TERMINE);
        Reservation r4 = reservation(moussa, saly, 12, 4, 5, ReservationStatus.CONFIRME);
        Reservation r5 = reservation(fatou, plateau, 7, 3, 1, ReservationStatus.CONFIRME);
        Reservation r6 = reservation(aminata, almadies, 20, 5, 3, ReservationStatus.EN_ATTENTE);
        Reservation r7 = reservation(cheikh, lompoul, 30, 2, 2, ReservationStatus.EN_ATTENTE);
        Reservation r8 = reservation(aminata, somone, 9, 2, 2, ReservationStatus.ANNULE);
        Reservation r9 = reservation(moussa, ngor, 45, 2, 2, ReservationStatus.EN_ATTENTE);
        reservationRepository.saveAll(List.of(r1, r2, r3, r4, r5, r6, r7, r8, r9));

        // --- Paiements simulés : total pour les séjours passés, acompte pour certains séjours à venir ---
        paymentRepository.saveAll(List.of(
            payment(r1, PaymentMethod.WAVE, r1.getPrixTotal(), "+221774445566"),
            payment(r2, PaymentMethod.ORANGE_MONEY, r2.getPrixTotal(), "+221775556677"),
            payment(r3, PaymentMethod.WAVE, r3.getPrixTotal(), "+221776667788"),
            payment(r4, PaymentMethod.WAVE, Math.round(r4.getPrixTotal() * 0.3), "+221774445566"),
            payment(r5, PaymentMethod.ORANGE_MONEY, r5.getPrixTotal(), "+221775556677")
        ));

        // --- Avis (uniquement sur des séjours effectués) ---
        reviewRepository.saveAll(List.of(
            review(moussa, almadies, 5, "Vue magnifique et appartement très propre. Awa est une hôte très réactive."),
            review(fatou, saintLouis, 4, "Maison pleine de charme, très bien située. Un peu bruyant le week-end."),
            review(cheikh, saly, 5, "Parfait pour une famille, la piscine a fait le bonheur des enfants.")
        ));

        // --- Favoris ---
        favoriRepository.saveAll(List.of(
            favori(moussa, saintLouis), favori(moussa, lompoul),
            favori(fatou, saly), favori(aminata, almadies), favori(aminata, capSkirring)
        ));

        // --- Réclamations ---
        reclamationRepository.saveAll(List.of(
            reclamation(fatou, saintLouis, "Climatisation en panne",
                "La climatisation de la deuxième chambre ne fonctionnait pas pendant le séjour.", ReclamationStatus.RESOLU),
            reclamation(cheikh, saly, "Caution non restituée",
                "La caution n'a pas encore été rendue une semaine après le départ.", ReclamationStatus.EN_TRAITEMENT),
            reclamation(moussa, saly, "Question sur l'accès",
                "Je n'ai pas reçu les instructions d'accès pour mon prochain séjour.", ReclamationStatus.EN_ATTENTE)
        ));

        // --- Notifications ---
        notificationRepository.saveAll(List.of(
            notification(admin, "Nouvelle annonce à valider : « Case à impluvium au Cap Skirring ».", NotificationType.SYSTEM, false),
            notification(admin, "Nouvelle réclamation : « Question sur l'accès ».", NotificationType.SYSTEM, false),
            notification(awa, "Nouvelle réservation reçue pour « Appartement vue mer aux Almadies ».", NotificationType.RESERVATION, false),
            notification(khady, "Paiement reçu pour « Villa avec piscine à Saly ». Réservation confirmée.", NotificationType.PAIEMENT, true),
            notification(moussa, "Votre réservation pour « Villa avec piscine à Saly » est confirmée.", NotificationType.RESERVATION, false),
            notification(fatou, "Votre réclamation « Climatisation en panne » est passée au statut RESOLU.", NotificationType.SYSTEM, true),
            notification(aminata, "Votre réservation pour « Bungalow sur la lagune de la Somone » a été annulée.", NotificationType.RESERVATION, false)
        ));

        log.info("Données de démo créées : {} utilisateurs, {} logements, {} réservations (voir DEMO.md).",
            userRepository.count(), logementRepository.count(), reservationRepository.count());
    }

    private User user(String firstName, String lastName, String email, Role role, String phone, String ville, String hash) {
        return User.builder().firstName(firstName).lastName(lastName).email(email).password(hash)
            .role(role).phone(phone).ville(ville).pays("Sénégal")
            .avatar("https://i.pravatar.cc/150?u=" + email).build();
    }

    private Logement logement(User owner, String titre, String description, double prix, int capacite,
                              String adresse, String ville, double lat, double lon, LogementStatus statut,
                              List<String> equipements, List<String[]> espaces, String imageSeed) {
        Logement l = Logement.builder().titre(titre).description(description).prixJour(prix).capacite(capacite)
            .adresse(adresse).ville(ville).pays("Sénégal").latitude(lat).longitude(lon).statut(statut)
            .proprietaire(owner).images(new ArrayList<>()).equipements(new ArrayList<>()).espaces(new ArrayList<>())
            .build();
        for (int i = 1; i <= 3; i++) {
            l.getImages().add(Image.builder().logement(l)
                .url("https://picsum.photos/seed/hergo-" + imageSeed + "-" + i + "/800/600").build());
        }
        equipements.forEach(nom -> l.getEquipements().add(Equipement.builder().logement(l).nom(nom).build()));
        espaces.forEach(e -> l.getEspaces().add(Espace.builder().logement(l).nom(e[0]).description(e[1]).build()));
        return l;
    }

    /** @param startInDays décalage par rapport à aujourd'hui (négatif = séjour passé) */
    private Reservation reservation(User voyageur, Logement logement, int startInDays, int nights, int personnes,
                                    ReservationStatus statut) {
        LocalDate debut = today.plusDays(startInDays);
        LocalDate fin = debut.plusDays(nights);
        return Reservation.builder().voyageur(voyageur).logement(logement).dateDebut(debut).dateFin(fin)
            .nombrePersonnes(personnes).prixTotal(ChronoUnit.DAYS.between(debut, fin) * logement.getPrixJour())
            .statut(statut).build();
    }

    private Payment payment(Reservation r, PaymentMethod method, double amount, String phone) {
        return Payment.builder().reservation(r).paymentMethod(method).amount(amount).currency("XOF")
            .status(PaymentStatus.SUCCESS).phoneNumber(phone)
            .transactionReference("DEMO-" + String.format("%04d", r.getId())).build();
    }

    private Review review(User voyageur, Logement logement, int note, String commentaire) {
        return Review.builder().voyageur(voyageur).logement(logement).note(note).commentaire(commentaire).build();
    }

    private Favori favori(User voyageur, Logement logement) {
        return Favori.builder().voyageur(voyageur).logement(logement).build();
    }

    private Reclamation reclamation(User voyageur, Logement logement, String sujet, String description, ReclamationStatus statut) {
        return Reclamation.builder().voyageur(voyageur).logement(logement).sujet(sujet).description(description).statut(statut).build();
    }

    private Notification notification(User user, String message, NotificationType type, boolean lu) {
        return Notification.builder().user(user).message(message).type(type).lu(lu).build();
    }
}
