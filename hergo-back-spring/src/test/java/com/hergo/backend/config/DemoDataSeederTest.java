package com.hergo.backend.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hergo.backend.entity.enums.ReservationStatus;
import com.hergo.backend.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Vérifie le jeu de données de démo décrit dans DEMO.md (base H2 séparée). */
@SpringBootTest(properties = {
    "app.seed.enabled=true",
    "app.seed.password=Seed-Test-Password-1",
    "spring.datasource.url=jdbc:h2:mem:seedtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class DemoDataSeederTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired DemoDataSeeder seeder;
    @Autowired UserRepository userRepository;
    @Autowired LogementRepository logementRepository;
    @Autowired ReservationRepository reservationRepository;
    @Autowired ReviewRepository reviewRepository;

    @Test
    @DisplayName("Le jeu de démo est créé une seule fois et respecte les règles métier")
    void seedsConsistentData() throws Exception {
        assertThat(userRepository.count()).isEqualTo(9);
        assertThat(logementRepository.count()).isEqualTo(10);
        assertThat(reservationRepository.count()).isEqualTo(9);

        // Relancer ne duplique rien
        seeder.run();
        assertThat(userRepository.count()).isEqualTo(9);

        // Aucun avis sans séjour terminé
        reviewRepository.findAll().forEach(r -> assertThat(reservationRepository.findByVoyageurId(r.getVoyageur().getId()))
            .anyMatch(res -> res.getLogement().getId().equals(r.getLogement().getId())
                && res.getStatut() == ReservationStatus.TERMINE));

        // Seules les 7 annonces publiées sont visibles publiquement
        mvc.perform(get("/logements")).andExpect(status().isOk()).andExpect(jsonPath("$.logements.length()").value(7));

        // Les comptes de démo fonctionnent, le compte suspendu est refusé
        String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@hergo.sn\",\"password\":\"Seed-Test-Password-1\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode admin = json.readTree(body);
        assertThat(admin.get("user").get("role").asText()).isEqualTo("ADMIN");

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ousmane.diallo@hergo.sn\",\"password\":\"Seed-Test-Password-1\"}"))
            .andExpect(status().isForbidden());

        mvc.perform(get("/admin/statistics").header("Authorization", "Bearer " + admin.get("token").asText()))
            .andExpect(jsonPath("$.statistics.pendingLogementCount").value(1));
    }
}
