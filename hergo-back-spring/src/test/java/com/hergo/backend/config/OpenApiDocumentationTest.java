package com.hergo.backend.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La documentation Swagger est générée, complète et indique correctement les routes publiques. */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    @DisplayName("Chaque route est documentée et les routes publiques n'exigent pas de token")
    void documentsAllEndpoints() throws Exception {
        String raw = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        JsonNode doc = json.readTree(raw);

        assertThat(doc.at("/info/title").asText()).isEqualTo("API HERGO");
        assertThat(doc.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");

        List<String> sansResume = new ArrayList<>();
        doc.get("paths").fields().forEachRemaining(path -> path.getValue().fields().forEachRemaining(op -> {
            if (!op.getValue().hasNonNull("summary")) sansResume.add(op.getKey().toUpperCase() + " " + path.getKey());
        }));
        assertThat(sansResume).as("routes sans description").isEmpty();

        // Les routes publiques déclarent une liste de sécurité vide
        assertThat(doc.at("/paths/~1auth~1login/post/security").isArray()).isTrue();
        assertThat(doc.at("/paths/~1auth~1login/post/security")).isEmpty();
        assertThat(doc.at("/paths/~1logements/get/security")).isEmpty();
        // Une route protégée hérite du token
        assertThat(doc.at("/paths/~1reservations/get/security").isMissingNode()).isTrue();
    }

    @Test
    @DisplayName("L'interface Swagger UI est accessible")
    void swaggerUiIsServed() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
