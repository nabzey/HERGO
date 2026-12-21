package com.hergo.backend.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hergo.backend.entity.User;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Parcours complet à travers l'API (sécurité + services + base H2) :
 * inscription, publication, validation admin, réservation, paiement simulé.
 * Les identifiants T-xx renvoient au plan de tests du mémoire (chapitre 7).
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    String voyageurToken;
    String voyageur2Token;
    String hoteToken;
    String adminToken;
    long logementId;
    long reservationId;
    final LocalDate debut = LocalDate.now().plusDays(10);
    final LocalDate fin = debut.plusDays(2);

    @BeforeAll
    void seedAdmin() {
        // Un administrateur ne peut pas s'inscrire par l'API : il est créé en base
        userRepository.save(User.builder().firstName("Admin").lastName("Hergo").email("admin@hergo.test")
            .password(passwordEncoder.encode("AdminPass123")).role(Role.ADMIN).build());
    }

    private ResultActions call(MockHttpServletRequestBuilder req, String token, Object body) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req);
    }

    private JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String register(String name, String email, String role) throws Exception {
        ResultActions r = call(post("/auth/register"), null,
            Map.of("name", name, "email", email, "password", "MotDePasse123", "role", role))
            .andExpect(status().isCreated());
        return body(r).get("token").asText();
    }

    @Test @Order(1)
    @DisplayName("T-01 : un compte est créé si les données sont valides, sans exposer le mot de passe")
    void registerCreatesAccount() throws Exception {
        ResultActions r = call(post("/auth/register"), null,
            Map.of("name", "Moussa Fall", "email", "moussa@hergo.test", "password", "MotDePasse123", "role", "VOYAGEUR"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.firstName").value("Moussa"))
            .andExpect(jsonPath("$.user.lastName").value("Fall"))
            .andExpect(jsonPath("$.user.role").value("VOYAGEUR"))
            .andExpect(jsonPath("$.token").isNotEmpty());
        voyageurToken = body(r).get("token").asText();
        String raw = r.andReturn().getResponse().getContentAsString();
        assertThat(raw).doesNotContain("password").doesNotContain("MotDePasse123");

        voyageur2Token = register("Fatou Sow", "fatou@hergo.test", "VOYAGEUR");
        hoteToken = register("Awa Diop", "awa@hergo.test", "HOTE");
    }

    @Test @Order(2)
    @DisplayName("T-01 : les données invalides et les doublons sont refusés")
    void registerRejectsInvalidData() throws Exception {
        call(post("/auth/register"), null, Map.of("name", "X", "email", "pas-un-email", "password", "MotDePasse123"))
            .andExpect(status().isBadRequest());
        call(post("/auth/register"), null, Map.of("name", "X Y", "email", "court@hergo.test", "password", "123"))
            .andExpect(status().isBadRequest());
        call(post("/auth/register"), null,
            Map.of("name", "Moussa Fall", "email", "moussa@hergo.test", "password", "MotDePasse123"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Un compte avec cet email existe déjà."));
    }

    @Test @Order(3)
    @DisplayName("T-09 : on ne peut pas s'inscrire comme administrateur")
    void cannotRegisterAsAdmin() throws Exception {
        call(post("/auth/register"), null,
            Map.of("name", "Pirate", "email", "pirate@hergo.test", "password", "MotDePasse123", "role", "ADMIN"))
            .andExpect(status().isBadRequest());
    }

    @Test @Order(4)
    @DisplayName("T-01 : connexion et refus d'un mauvais mot de passe")
    void login() throws Exception {
        ResultActions r = call(post("/auth/login"), null, Map.of("email", "admin@hergo.test", "password", "AdminPass123"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role").value("ADMIN"));
        adminToken = body(r).get("token").asText();

        call(post("/auth/login"), null, Map.of("email", "admin@hergo.test", "password", "mauvais"))
            .andExpect(status().isUnauthorized());
    }

    @Test @Order(5)
    @DisplayName("T-09 : une route protégée sans token renvoie 401")
    void unauthenticatedIsRejected() throws Exception {
        call(get("/reservations"), null, null).andExpect(status().isUnauthorized());
        call(get("/auth/me"), null, null).andExpect(status().isUnauthorized());
        call(get("/auth/me"), "token.invalide.xyz", null).andExpect(status().isUnauthorized());
    }

    @Test @Order(6)
    @DisplayName("T-02 : un voyageur ne peut ni publier une annonce ni accéder à l'administration")
    void roleRestrictions() throws Exception {
        call(post("/logements"), voyageurToken, Map.of("titre", "x")).andExpect(status().isForbidden());
        call(get("/admin/users"), voyageurToken, null).andExpect(status().isForbidden());
        call(get("/admin/users"), hoteToken, null).andExpect(status().isForbidden());
        call(get("/admin/users"), adminToken, null).andExpect(status().isOk());
    }

    @Test @Order(7)
    @DisplayName("T-04 : l'hôte crée une annonce, soumise à validation et invisible du public")
    void hostCreatesLogement() throws Exception {
        ResultActions r = call(post("/logements"), hoteToken, Map.of(
            "titre", "Villa Saly", "description", "Villa avec piscine", "prixJour", 40000,
            "capacite", 4, "adresse", "Route de Saly", "ville", "Saly",
            "statut", "PUBLIE")) // l'hôte ne peut pas s'auto-publier
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.logement.statut").value("EN_ATTENTE"))
            .andExpect(jsonPath("$.logement.pays").value("Sénégal"));
        logementId = body(r).get("logement").get("id").asLong();

        call(put("/logements/" + logementId + "/equipements"), hoteToken, Map.of("equipements", java.util.List.of("Wifi", "Piscine")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.logement.equipements.length()").value(2));

        JsonNode publics = body(call(get("/logements"), null, null).andExpect(status().isOk()));
        assertThat(publics.get("logements")).isEmpty();
        call(get("/logements/" + logementId), null, null).andExpect(status().isNotFound());
        call(get("/logements/" + logementId), hoteToken, null).andExpect(status().isOk());
    }

    @Test @Order(8)
    @DisplayName("T-04 : un hôte ne peut pas modifier l'annonce d'un autre hôte")
    void hostCannotEditOthersLogement() throws Exception {
        String autreHote = register("Ibou Ndiaye", "ibou@hergo.test", "HOTE");
        call(put("/logements/" + logementId), autreHote, Map.of("titre", "Volée"))
            .andExpect(status().isForbidden());
    }

    @Test @Order(9)
    @DisplayName("T-08 : l'administrateur valide l'annonce, qui devient visible")
    void adminPublishesLogement() throws Exception {
        call(put("/admin/logements/" + logementId + "/status"), adminToken, Map.of("statut", "publié"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.logement.statut").value("PUBLIE"));
        call(get("/logements"), null, null)
            .andExpect(jsonPath("$.logements.length()").value(1))
            .andExpect(jsonPath("$.logements[0].proprietaire.firstName").value("Awa"))
            .andExpect(jsonPath("$.logements[0].proprietaire.email").doesNotExist());
    }

    @Test @Order(10)
    @DisplayName("T-03 : la recherche filtre par ville, prix et capacité")
    void searchFilters() throws Exception {
        call(get("/logements?ville=saly"), null, null).andExpect(jsonPath("$.logements.length()").value(1));
        call(get("/logements?ville=Dakar"), null, null).andExpect(jsonPath("$.logements.length()").value(0));
        call(get("/logements?prixMax=30000"), null, null).andExpect(jsonPath("$.logements.length()").value(0));
        call(get("/logements?capacite=5"), null, null).andExpect(jsonPath("$.logements.length()").value(0));
    }

    @Test @Order(11)
    @DisplayName("T-05 : le voyageur réserve, l'hôte est notifié")
    void voyageurReserves() throws Exception {
        ResultActions r = call(post("/reservations"), voyageurToken, Map.of(
            "idLogement", logementId, "dateDebut", debut.toString(), "dateFin", fin.toString(), "nombrePersonnes", 2))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.reservation.statut").value("EN_ATTENTE"))
            .andExpect(jsonPath("$.reservation.prixTotal").value(80000.0))
            .andExpect(jsonPath("$.reservation.titre").value("Villa Saly"));
        reservationId = body(r).get("reservation").get("id").asLong();

        call(get("/notifications"), hoteToken, null)
            .andExpect(jsonPath("$.notifications[?(@.message =~ /.*Nouvelle réservation.*/)]").exists());
    }

    @Test @Order(12)
    @DisplayName("T-09 : un autre voyageur ne voit pas la réservation")
    void otherUserCannotSeeReservation() throws Exception {
        call(get("/reservations/" + reservationId), voyageur2Token, null).andExpect(status().isForbidden());
        call(put("/reservations/" + reservationId + "/status"), voyageurToken, Map.of("statut", "CONFIRME"))
            .andExpect(status().isForbidden());
    }

    @Test @Order(13)
    @DisplayName("T-07 : le paiement simulé confirme la réservation ; un mauvais montant est refusé")
    void payment() throws Exception {
        call(post("/payments/simulate-mobile-money"), voyageurToken, Map.of(
            "reservationId", reservationId, "amount", 10, "method", "WAVE", "phoneNumber", "+221770000000"))
            .andExpect(status().isBadRequest());

        call(post("/payments/simulate-mobile-money"), voyageurToken, Map.of(
            "reservationId", reservationId, "amount", 80000, "method", "WAVE", "phoneNumber", "+221770000000"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.reference").isNotEmpty());

        call(get("/reservations/" + reservationId), voyageurToken, null)
            .andExpect(jsonPath("$.reservation.statut").value("CONFIRME"));
    }

    @Test @Order(14)
    @DisplayName("T-06 : une réservation chevauchant une réservation confirmée est refusée")
    void overlapRejected() throws Exception {
        call(post("/reservations"), voyageur2Token, Map.of(
            "idLogement", logementId, "dateDebut", debut.plusDays(1).toString(),
            "dateFin", fin.plusDays(1).toString(), "nombrePersonnes", 1))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Ce logement n'est pas disponible pour les dates sélectionnées."));

        // Des dates libres restent réservables
        call(post("/reservations"), voyageur2Token, Map.of(
            "idLogement", logementId, "dateDebut", fin.toString(),
            "dateFin", fin.plusDays(1).toString(), "nombrePersonnes", 1))
            .andExpect(status().isCreated());
    }

    @Test @Order(15)
    @DisplayName("Avis : réservé aux voyageurs ayant séjourné, une seule fois")
    void reviews() throws Exception {
        call(post("/reviews"), voyageurToken, Map.of("idLogement", logementId, "note", 5, "commentaire", "Superbe"))
            .andExpect(status().isCreated());
        call(post("/reviews"), voyageurToken, Map.of("idLogement", logementId, "note", 4, "commentaire", "Encore"))
            .andExpect(status().isBadRequest());
        call(post("/reviews"), hoteToken, Map.of("idLogement", logementId, "note", 1, "commentaire", "Faux avis"))
            .andExpect(status().isBadRequest());
        call(post("/reviews"), voyageurToken, Map.of("idLogement", logementId, "note", 9, "commentaire", "x"))
            .andExpect(status().isBadRequest());
        call(get("/logements/" + logementId), null, null)
            .andExpect(jsonPath("$.logement.rating").value(5.0))
            .andExpect(jsonPath("$.logement.reviewCount").value(1));
    }

    @Test @Order(16)
    @DisplayName("Favoris : ajout idempotent, vérification et retrait")
    void favoris() throws Exception {
        call(post("/favoris"), voyageurToken, Map.of("idLogement", logementId)).andExpect(status().isOk());
        call(post("/favoris"), voyageurToken, Map.of("idLogement", logementId)).andExpect(status().isOk());
        call(get("/favoris"), voyageurToken, null)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].titre").value("Villa Saly"));
        call(get("/favoris/check/" + logementId), voyageurToken, null).andExpect(jsonPath("$.isFavori").value(true));
        call(delete("/favoris/" + logementId), voyageurToken, null).andExpect(status().isOk());
        call(get("/favoris/check/" + logementId), voyageurToken, null).andExpect(jsonPath("$.isFavori").value(false));
    }

    @Test @Order(17)
    @DisplayName("EF-11 : un compte suspendu par l'admin perd l'accès immédiatement")
    void suspendedUserLosesAccess() throws Exception {
        long id = body(call(get("/auth/me"), voyageur2Token, null)).get("user").get("id").asLong();
        call(put("/admin/users/" + id), adminToken, Map.of("status", "suspendu"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.status").value("SUSPENDU"));
        call(get("/reservations"), voyageur2Token, null).andExpect(status().isUnauthorized());
        call(post("/auth/login"), null, Map.of("email", "fatou@hergo.test", "password", "MotDePasse123"))
            .andExpect(status().isForbidden());
    }

    @Test @Order(18)
    @DisplayName("EF-12 : les statistiques reflètent les données")
    void statistics() throws Exception {
        call(get("/admin/statistics"), adminToken, null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statistics.logementCount").value(1))
            .andExpect(jsonPath("$.statistics.reservationCount").value(2))
            .andExpect(jsonPath("$.statistics.monthlyRevenues[0].total").value(80000.0));
    }

    @Test @Order(19)
    @DisplayName("T-10 : une erreur ne renvoie aucune trace technique")
    void errorsDoNotLeakInternals() throws Exception {
        String raw = call(get("/reservations/abc"), voyageurToken, null)
            .andExpect(status().isBadRequest())
            .andReturn().getResponse().getContentAsString();
        assertThat(raw).doesNotContain("Exception").doesNotContain("at com.hergo");
    }

    @Test @Order(20)
    @DisplayName("Le contrôle de santé est public")
    void health() throws Exception {
        call(get("/actuator/health"), null, null).andExpect(status().isOk());
    }
}
