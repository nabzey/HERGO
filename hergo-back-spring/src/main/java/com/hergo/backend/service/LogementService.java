package com.hergo.backend.service;

import com.hergo.backend.dto.request.LogementRequest;
import com.hergo.backend.dto.response.LogementResponse;
import com.hergo.backend.entity.*;
import com.hergo.backend.entity.enums.LogementStatus;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ForbiddenException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.LogementRepository;
import com.hergo.backend.repository.ReservationRepository;
import com.hergo.backend.repository.UserRepository;
import com.hergo.backend.util.EnumParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LogementService {

    private final LogementRepository logementRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final FileStorageService fileStorageService;
    private final DtoMapper mapper;

    /** Recherche publique : seules les annonces PUBLIE sont visibles. */
    @Transactional(readOnly = true)
    public List<LogementResponse> search(String ville, Double prixMin, Double prixMax, Integer capacite,
                                         LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut != null && dateFin != null && !dateDebut.isBefore(dateFin)) {
            throw new BusinessException("La date de départ doit être postérieure à la date d'arrivée.");
        }
        String villeFiltre = ville == null || ville.isBlank() ? null : ville.trim().toLowerCase();
        return logementRepository.findByStatut(LogementStatus.PUBLIE).stream()
            .filter(l -> villeFiltre == null
                || l.getVille().toLowerCase().contains(villeFiltre)
                || l.getTitre().toLowerCase().contains(villeFiltre))
            .filter(l -> prixMin == null || l.getPrixJour() >= prixMin)
            .filter(l -> prixMax == null || l.getPrixJour() <= prixMax)
            .filter(l -> capacite == null || l.getCapacite() >= capacite)
            .filter(l -> dateDebut == null || dateFin == null
                || !reservationRepository.existsOverlappingReservation(l.getId(), dateDebut, dateFin))
            .map(mapper::toLogement)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<LogementResponse> getAll() {
        return logementRepository.findAll().stream().map(mapper::toLogement).toList();
    }

    @Transactional(readOnly = true)
    public List<LogementResponse> getMine(User user) {
        return logementRepository.findByProprietaireId(user.getId()).stream().map(mapper::toLogement).toList();
    }

    /** Une annonce non publiée n'est visible que par son propriétaire et l'administrateur. */
    @Transactional(readOnly = true)
    public LogementResponse getById(Long id, Optional<User> viewer) {
        Logement l = find(id);
        if (l.getStatut() != LogementStatus.PUBLIE && viewer.map(u -> !canManage(l, u)).orElse(true)) {
            throw new ResourceNotFoundException("Logement non trouvé.");
        }
        return mapper.toLogement(l);
    }

    @Transactional
    public LogementResponse create(LogementRequest req, User owner) {
        String titre = req.resolvedTitre();
        Double prix = req.resolvedPrix();
        if (isBlank(titre)) throw new BusinessException("Titre requis.");
        if (isBlank(req.getDescription())) throw new BusinessException("Description requise.");
        if (prix == null) throw new BusinessException("Prix requis.");
        if (req.getCapacite() == null) throw new BusinessException("Capacité requise.");
        if (isBlank(req.getAdresse())) throw new BusinessException("Adresse requise.");
        if (isBlank(req.getVille())) throw new BusinessException("Ville requise.");

        Logement l = Logement.builder()
            .titre(titre.trim())
            .description(req.getDescription().trim())
            .prixJour(prix)
            .capacite(req.getCapacite())
            .adresse(req.getAdresse().trim())
            .ville(req.getVille().trim())
            .pays(isBlank(req.getPays()) ? "Sénégal" : req.getPays().trim())
            .longitude(req.getLongitude())
            .latitude(req.getLatitude())
            .statut(initialStatus(req.getStatut(), owner))
            .proprietaire(owner)
            .images(new ArrayList<>())
            .equipements(new ArrayList<>())
            .espaces(new ArrayList<>())
            .build();
        applyCollections(l, req.getImages(), req.getEquipements(), req.getEspaces());
        logementRepository.save(l);

        if (l.getStatut() == LogementStatus.EN_ATTENTE) {
            userRepository.findByRole(Role.ADMIN).forEach(admin -> notificationService.createSystemNotification(admin,
                "Nouvelle annonce à valider : « " + l.getTitre() + " »."));
        }
        return mapper.toLogement(l);
    }

    @Transactional
    public LogementResponse update(Long id, LogementRequest req, User user) {
        Logement l = findManageable(id, user);
        if (req.resolvedTitre() != null) l.setTitre(req.resolvedTitre().trim());
        if (req.getDescription() != null) l.setDescription(req.getDescription().trim());
        if (req.resolvedPrix() != null) l.setPrixJour(req.resolvedPrix());
        if (req.getCapacite() != null) l.setCapacite(req.getCapacite());
        if (req.getAdresse() != null) l.setAdresse(req.getAdresse().trim());
        if (req.getVille() != null) l.setVille(req.getVille().trim());
        if (req.getPays() != null) l.setPays(req.getPays().trim());
        if (req.getLongitude() != null) l.setLongitude(req.getLongitude());
        if (req.getLatitude() != null) l.setLatitude(req.getLatitude());
        if (req.getStatut() != null) {
            l.setStatut(initialStatus(req.getStatut(), user));
        } else if (user.getRole() != Role.ADMIN && l.getStatut() == LogementStatus.PUBLIE) {
            // Une annonce publiée modifiée par l'hôte repasse en validation
            l.setStatut(LogementStatus.EN_ATTENTE);
        }
        applyCollections(l, req.getImages(), req.getEquipements(), req.getEspaces());
        return mapper.toLogement(logementRepository.save(l));
    }

    @Transactional
    public void delete(Long id, User user) {
        logementRepository.delete(findManageable(id, user));
    }

    @Transactional
    public LogementResponse replaceImages(Long id, List<String> urls, User user) {
        Logement l = findManageable(id, user);
        applyCollections(l, urls == null ? List.of() : urls, null, null);
        return mapper.toLogement(logementRepository.save(l));
    }

    @Transactional
    public LogementResponse replaceEquipements(Long id, List<String> noms, User user) {
        Logement l = findManageable(id, user);
        applyCollections(l, null, noms == null ? List.of() : noms, null);
        return mapper.toLogement(logementRepository.save(l));
    }

    @Transactional
    public LogementResponse replaceEspaces(Long id, List<LogementRequest.EspaceRequest> espaces, User user) {
        Logement l = findManageable(id, user);
        applyCollections(l, null, null, espaces == null ? List.of() : espaces);
        return mapper.toLogement(logementRepository.save(l));
    }

    @Transactional
    public LogementResponse uploadImage(Long id, MultipartFile file, User user) {
        Logement l = findManageable(id, user);
        String url = fileStorageService.storeImage(file, "logements");
        l.getImages().add(Image.builder().url(url).logement(l).build());
        return mapper.toLogement(logementRepository.save(l));
    }

    /** Validation administrative d'une annonce (EF-10). */
    @Transactional
    public LogementResponse updateStatusByAdmin(Long id, String statut) {
        Logement l = find(id);
        LogementStatus newStatus = EnumParser.logementStatus(statut);
        l.setStatut(newStatus);
        String message = switch (newStatus) {
            case PUBLIE -> "Votre annonce « " + l.getTitre() + " » a été validée et publiée.";
            case REJETE -> "Votre annonce « " + l.getTitre() + " » a été refusée.";
            default -> "Le statut de votre annonce « " + l.getTitre() + " » est passé à " + newStatus.name() + ".";
        };
        notificationService.createSystemNotification(l.getProprietaire(), message);
        return mapper.toLogement(logementRepository.save(l));
    }

    @Transactional
    public void deleteByAdmin(Long id) {
        logementRepository.delete(find(id));
    }

    /** Un hôte ne peut que soumettre (EN_ATTENTE) ou garder en BROUILLON ; seul l'admin publie ou rejette. */
    private LogementStatus initialStatus(String requested, User user) {
        LogementStatus status = requested == null ? LogementStatus.EN_ATTENTE : EnumParser.logementStatus(requested);
        if (user.getRole() == Role.ADMIN) return status;
        return status == LogementStatus.BROUILLON ? LogementStatus.BROUILLON : LogementStatus.EN_ATTENTE;
    }

    private void applyCollections(Logement l, List<String> images, List<String> equipements,
                                  List<LogementRequest.EspaceRequest> espaces) {
        if (images != null) {
            l.getImages().clear();
            images.stream().filter(u -> !isBlank(u))
                .forEach(u -> l.getImages().add(Image.builder().url(u.trim()).logement(l).build()));
        }
        if (equipements != null) {
            l.getEquipements().clear();
            equipements.stream().filter(n -> !isBlank(n)).distinct()
                .forEach(n -> l.getEquipements().add(Equipement.builder().nom(n.trim()).logement(l).build()));
        }
        if (espaces != null) {
            l.getEspaces().clear();
            espaces.stream().filter(e -> e != null && !isBlank(e.nom()))
                .forEach(e -> l.getEspaces().add(Espace.builder().nom(e.nom().trim())
                    .description(e.description()).logement(l).build()));
        }
    }

    private Logement find(Long id) {
        return logementRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Logement non trouvé."));
    }

    private Logement findManageable(Long id, User user) {
        Logement l = find(id);
        if (!canManage(l, user)) {
            throw new ForbiddenException("Vous ne pouvez modifier que vos propres logements.");
        }
        return l;
    }

    private boolean canManage(Logement l, User user) {
        return user.getRole() == Role.ADMIN || l.getProprietaire().getId().equals(user.getId());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
